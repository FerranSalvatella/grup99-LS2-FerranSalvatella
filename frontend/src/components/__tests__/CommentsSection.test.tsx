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
  default: { get: jest.fn(), post: jest.fn() },
}));
const mockedGet = axios.get as jest.Mock;
const mockedPost = axios.post as jest.Mock;

const existingComments = [{ id: 1, text: 'Nice music!', author: 'bob', createdAt: '2026-11-28T20:05:00' }];
const newComment = { id: 2, text: 'I agree', author: 'anna', createdAt: '2026-11-28T21:00:00' };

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
});
