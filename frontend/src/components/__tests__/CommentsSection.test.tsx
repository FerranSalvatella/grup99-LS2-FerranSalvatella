import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import axios from 'axios';
import { Provider } from 'react-redux';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { logIn } from '../../store/authSlice';
import { setupStore } from '../../store/store';
import CommentsSection from '../CommentsSection';

jest.mock('axios', () => ({
  __esModule: true,
  default: { get: jest.fn(), post: jest.fn(), delete: jest.fn() },
}));
const mockedGet = axios.get as jest.Mock;
const mockedPost = axios.post as jest.Mock;
const mockedDelete = axios.delete as jest.Mock;

const existingComments = [
  {
    id: 1,
    text: 'Nice music!',
    author: 'bob',
    createdAt: '2026-11-28T20:05:00',
    replies: [],
    likeCount: 0,
    likedByMe: false,
  },
];
const newComment = {
  id: 2,
  text: 'I agree',
  author: 'anna',
  createdAt: '2026-11-28T21:00:00',
  replies: [],
  likeCount: 0,
  likedByMe: false,
};
const newReply = {
  id: 3,
  text: 'Me too',
  author: 'anna',
  createdAt: '2026-11-28T21:30:00',
  replies: [],
  likeCount: 0,
  likedByMe: false,
};

// The section is shown on the page of video 7; /login is a fake login page to check the link
function renderCommentsSection(store = setupStore()) {
  render(
    <Provider store={store}>
      <MemoryRouter initialEntries={['/videos/7']}>
        <Routes>
          <Route path="/videos/:id" element={<CommentsSection videoId="7" />} />
          <Route path="/login" element={<p>Fake login page</p>} />
        </Routes>
      </MemoryRouter>
    </Provider>
  );
}

async function createStoreWithAnnaLoggedIn() {
  mockedPost.mockResolvedValueOnce({ data: { id: 1, username: 'anna', email: 'anna@example.com' } });
  const store = setupStore();
  await store.dispatch(logIn({ email: 'anna@example.com', password: 'secret123' }));
  return store;
}

describe('CommentsSection', () => {
  beforeEach(() => {
    mockedGet.mockReset();
    mockedPost.mockReset();
    mockedDelete.mockReset();
  });

  // ----- The list of comments -----

  it('asks the API for the comments of the video', async () => {
    mockedGet.mockResolvedValue({ data: existingComments });

    renderCommentsSection();
    await screen.findByText('Nice music!');

    // In the tests API_BASE_URL is "other" (see jest.setup.ts)
    expect(mockedGet).toHaveBeenCalledWith('other/videos/7/comments');
  });

  it('shows a title and the comments with author and date', async () => {
    mockedGet.mockResolvedValue({ data: existingComments });

    renderCommentsSection();

    expect(screen.getByRole('heading', { name: 'Comments' })).toBeInTheDocument();
    expect(await screen.findByText('Nice music!')).toBeInTheDocument();
    expect(screen.getByText('bob')).toBeInTheDocument();
    expect(screen.getByText('28/11/2026 20:05')).toBeInTheDocument();
  });

  it('shows a message while the comments arrive', () => {
    mockedGet.mockReturnValue(new Promise(() => {}));

    renderCommentsSection();

    expect(screen.getByText('Loading comments...')).toBeInTheDocument();
  });

  it('shows a message when the comments cannot be loaded', async () => {
    mockedGet.mockRejectedValue(new Error('Network Error'));

    renderCommentsSection();

    expect(await screen.findByText('Could not load the comments.')).toBeInTheDocument();
  });

  // ----- Visitor -----

  it('shows "Log in to comment" to a visitor instead of the box', async () => {
    mockedGet.mockResolvedValue({ data: existingComments });

    renderCommentsSection();
    await screen.findByText('Nice music!');

    expect(screen.getByRole('link', { name: 'Log in to comment' })).toHaveAttribute('href', '/login');
    expect(screen.queryByLabelText('Write a comment')).not.toBeInTheDocument();
  });

  it('sends the visitor to the login page', async () => {
    mockedGet.mockResolvedValue({ data: [] });
    renderCommentsSection();

    await userEvent.click(await screen.findByRole('link', { name: 'Log in to comment' }));

    expect(screen.getByText('Fake login page')).toBeInTheDocument();
  });

  // ----- Logged user -----

  it('shows a box to write a comment to a logged user', async () => {
    const annaStore = await createStoreWithAnnaLoggedIn();
    mockedGet.mockResolvedValue({ data: existingComments });

    renderCommentsSection(annaStore);

    expect(await screen.findByLabelText('Write a comment')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Comment' })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Log in to comment' })).not.toBeInTheDocument();
  });

  it('sends the comment with the session and shows it first at once', async () => {
    const annaStore = await createStoreWithAnnaLoggedIn();
    mockedGet.mockResolvedValue({ data: existingComments });
    mockedPost.mockResolvedValue({ data: newComment });
    renderCommentsSection(annaStore);

    await userEvent.type(await screen.findByLabelText('Write a comment'), 'I agree');
    await userEvent.click(screen.getByRole('button', { name: 'Comment' }));

    expect(mockedPost).toHaveBeenLastCalledWith(
      'other/videos/7/comments',
      { text: 'I agree' },
      { withCredentials: true }
    );
    const items = await screen.findAllByRole('listitem');
    expect(within(items[0]).getByText('I agree')).toBeInTheDocument();
    expect(within(items[1]).getByText('Nice music!')).toBeInTheDocument();
    expect(screen.getByLabelText('Write a comment')).toHaveValue('');
  });

  it('does not send an empty comment', async () => {
    const annaStore = await createStoreWithAnnaLoggedIn();
    mockedGet.mockResolvedValue({ data: [] });
    renderCommentsSection(annaStore);

    await userEvent.type(await screen.findByLabelText('Write a comment'), '   ');
    await userEvent.click(screen.getByRole('button', { name: 'Comment' }));

    expect(screen.getByText('Write something before sending.')).toBeInTheDocument();
    // Only the login call: no comment was sent
    expect(mockedPost).toHaveBeenCalledTimes(1);
  });

  it('shows an error and keeps the text when the comment cannot be sent', async () => {
    const annaStore = await createStoreWithAnnaLoggedIn();
    mockedGet.mockResolvedValue({ data: [] });
    mockedPost.mockRejectedValue({ response: { status: 400 } });
    renderCommentsSection(annaStore);

    await userEvent.type(await screen.findByLabelText('Write a comment'), 'I agree');
    await userEvent.click(screen.getByRole('button', { name: 'Comment' }));

    expect(await screen.findByText('Could not send the comment.')).toBeInTheDocument();
    expect(screen.getByLabelText('Write a comment')).toHaveValue('I agree');
  });

  // ----- Replies (PG-43) -----

  it('does not show "Reply" buttons to a visitor', async () => {
    mockedGet.mockResolvedValue({ data: existingComments });

    renderCommentsSection();
    await screen.findByText('Nice music!');

    expect(screen.queryByRole('button', { name: 'Reply' })).not.toBeInTheDocument();
  });

  it('shows a "Reply" button on each comment to a logged user', async () => {
    const annaStore = await createStoreWithAnnaLoggedIn();
    mockedGet.mockResolvedValue({ data: existingComments });

    renderCommentsSection(annaStore);

    expect(await screen.findByRole('button', { name: 'Reply' })).toBeInTheDocument();
  });

  it('opens a reply box for the chosen comment', async () => {
    const annaStore = await createStoreWithAnnaLoggedIn();
    mockedGet.mockResolvedValue({ data: existingComments });
    renderCommentsSection(annaStore);

    await userEvent.click(await screen.findByRole('button', { name: 'Reply' }));

    expect(screen.getByText('Replying to bob')).toBeInTheDocument();
    expect(screen.getByLabelText('Write a reply')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Send reply' })).toBeInTheDocument();
  });

  it('sends the reply with the session and shows it under the comment at once', async () => {
    const annaStore = await createStoreWithAnnaLoggedIn();
    mockedGet.mockResolvedValue({ data: existingComments });
    mockedPost.mockResolvedValue({ data: newReply });
    renderCommentsSection(annaStore);

    await userEvent.click(await screen.findByRole('button', { name: 'Reply' }));
    await userEvent.type(screen.getByLabelText('Write a reply'), 'Me too');
    await userEvent.click(screen.getByRole('button', { name: 'Send reply' }));

    expect(mockedPost).toHaveBeenLastCalledWith(
      'other/comments/1/replies',
      { text: 'Me too' },
      { withCredentials: true }
    );
    const replies = await screen.findByRole('list', { name: 'Replies to bob' });
    expect(within(replies).getByText('Me too')).toBeInTheDocument();
    expect(screen.queryByLabelText('Write a reply')).not.toBeInTheDocument();
  });

  it('closes the reply box without sending when Cancel is clicked', async () => {
    const annaStore = await createStoreWithAnnaLoggedIn();
    mockedGet.mockResolvedValue({ data: existingComments });
    renderCommentsSection(annaStore);

    await userEvent.click(await screen.findByRole('button', { name: 'Reply' }));
    await userEvent.click(screen.getByRole('button', { name: 'Cancel' }));

    expect(screen.queryByLabelText('Write a reply')).not.toBeInTheDocument();
    // Only the login call: no reply was sent
    expect(mockedPost).toHaveBeenCalledTimes(1);
  });

  it('does not send an empty reply', async () => {
    const annaStore = await createStoreWithAnnaLoggedIn();
    mockedGet.mockResolvedValue({ data: existingComments });
    renderCommentsSection(annaStore);

    await userEvent.click(await screen.findByRole('button', { name: 'Reply' }));
    await userEvent.type(screen.getByLabelText('Write a reply'), '   ');
    await userEvent.click(screen.getByRole('button', { name: 'Send reply' }));

    expect(screen.getByText('Write something before sending.')).toBeInTheDocument();
    expect(mockedPost).toHaveBeenCalledTimes(1);
  });

  it('shows an error and keeps the reply box when the reply cannot be sent', async () => {
    const annaStore = await createStoreWithAnnaLoggedIn();
    mockedGet.mockResolvedValue({ data: existingComments });
    mockedPost.mockRejectedValue({ response: { status: 400 } });
    renderCommentsSection(annaStore);

    await userEvent.click(await screen.findByRole('button', { name: 'Reply' }));
    await userEvent.type(screen.getByLabelText('Write a reply'), 'Me too');
    await userEvent.click(screen.getByRole('button', { name: 'Send reply' }));

    expect(await screen.findByText('Could not send the reply.')).toBeInTheDocument();
    expect(screen.getByLabelText('Write a reply')).toHaveValue('Me too');
  });

  // ----- Likes (PG-44) -----

  const likedReply = {
    id: 4,
    text: 'Great',
    author: 'carl',
    createdAt: '2026-11-28T21:10:00',
    replies: [],
    likeCount: 1,
    likedByMe: true,
  };
  const commentWithReply = { ...existingComments[0], likeCount: 2, likedByMe: false, replies: [likedReply] };

  it('shows the likes but no "Like" buttons to a visitor', async () => {
    mockedGet.mockResolvedValue({ data: [commentWithReply] });

    renderCommentsSection();

    expect(await screen.findByText('2 likes')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Like' })).not.toBeInTheDocument();
  });

  it('likes a comment with the session and shows the new number at once', async () => {
    const annaStore = await createStoreWithAnnaLoggedIn();
    mockedGet.mockResolvedValue({ data: [commentWithReply] });
    mockedPost.mockResolvedValue({ data: { likeCount: 3, likedByMe: true } });
    renderCommentsSection(annaStore);

    await userEvent.click((await screen.findAllByRole('button', { name: 'Like' }))[0]);

    expect(mockedPost).toHaveBeenLastCalledWith('other/comments/1/like', null, { withCredentials: true });
    expect(await screen.findByText('3 likes')).toBeInTheDocument();
    expect(screen.getAllByRole('button', { name: 'Like' })[0]).toHaveAttribute('aria-pressed', 'true');
  });

  it('removes my like when I click again on a liked reply', async () => {
    const annaStore = await createStoreWithAnnaLoggedIn();
    mockedGet.mockResolvedValue({ data: [commentWithReply] });
    mockedDelete.mockResolvedValue({ data: { likeCount: 0, likedByMe: false } });
    renderCommentsSection(annaStore);

    // The second "Like" button is the one of the reply, which I already like
    await userEvent.click((await screen.findAllByRole('button', { name: 'Like' }))[1]);

    expect(mockedDelete).toHaveBeenCalledWith('other/comments/4/like', { withCredentials: true });
    const replies = screen.getByRole('list', { name: 'Replies to bob' });
    expect(await within(replies).findByText('0 likes')).toBeInTheDocument();
    expect(within(replies).getByRole('button', { name: 'Like' })).toHaveAttribute('aria-pressed', 'false');
  });

  it('shows an error when the like cannot be saved', async () => {
    const annaStore = await createStoreWithAnnaLoggedIn();
    mockedGet.mockResolvedValue({ data: [commentWithReply] });
    mockedPost.mockRejectedValue({ response: { status: 500 } });
    renderCommentsSection(annaStore);

    await userEvent.click((await screen.findAllByRole('button', { name: 'Like' }))[0]);

    expect(await screen.findByText('Could not save the like.')).toBeInTheDocument();
    expect(screen.getByText('2 likes')).toBeInTheDocument();
  });
});
