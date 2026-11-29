import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import axios from 'axios';
import { Provider } from 'react-redux';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { logIn } from '../../store/authSlice';
import { setupStore } from '../../store/store';
import EditVideoPage from '../EditVideoPage';

jest.mock('axios', () => ({
  __esModule: true,
  default: {
    get: jest.fn(),
    post: jest.fn(),
    put: jest.fn(),
    isAxiosError: (value: { isAxiosError?: boolean }) => value.isAxiosError === true,
  },
}));
const mockedGet = axios.get as jest.Mock;
const mockedPost = axios.post as jest.Mock;
const mockedPut = axios.put as jest.Mock;

const annaVideo = {
  id: 7,
  title: 'My cat',
  description: 'My cat playing',
  author: 'anna',
  tags: ['cat', 'funny'],
  videoUrl: '/media/abc.mp4',
  thumbnailUrl: null,
  duration: 0,
  category: 'Animals',
};

// The edit page is at /videos/7/edit; /videos/7 is a fake video page to check the navigation
function renderEditPage(store: ReturnType<typeof setupStore>) {
  render(
    <Provider store={store}>
      <MemoryRouter initialEntries={['/videos/7/edit']}>
        <Routes>
          <Route path="/videos/:id/edit" element={<EditVideoPage />} />
          <Route path="/videos/:id" element={<p>Fake video page</p>} />
        </Routes>
      </MemoryRouter>
    </Provider>
  );
}

async function createStoreLoggedInAs(username: string) {
  mockedPost.mockResolvedValueOnce({ data: { id: 1, username: username, email: username + '@example.com' } });
  const store = setupStore();
  await store.dispatch(logIn({ email: username + '@example.com', password: 'secret123' }));
  return store;
}

describe('EditVideoPage', () => {
  beforeEach(() => {
    mockedGet.mockReset();
    mockedPost.mockReset();
    mockedPut.mockReset();
  });

  // ----- Loading -----

  it('asks the API for the video of the url', async () => {
    mockedGet.mockResolvedValue({ data: annaVideo });

    renderEditPage(await createStoreLoggedInAs('anna'));
    await screen.findByRole('heading', { name: 'Edit video' });

    // In the tests API_BASE_URL is "other" (see jest.setup.ts)
    expect(mockedGet).toHaveBeenCalledWith('other/videos/7');
  });

  it('shows a loading message while the video arrives', async () => {
    mockedGet.mockReturnValue(new Promise(() => {}));

    renderEditPage(await createStoreLoggedInAs('anna'));

    expect(screen.getByText('Loading video...')).toBeInTheDocument();
  });

  it('shows "Video not found." when the API answers 404', async () => {
    mockedGet.mockRejectedValue({ isAxiosError: true, response: { status: 404 } });

    renderEditPage(await createStoreLoggedInAs('anna'));

    expect(await screen.findByText('Video not found.')).toBeInTheDocument();
  });

  // ----- Not the owner -----

  it('does not show the form to a user who is not the owner', async () => {
    mockedGet.mockResolvedValue({ data: annaVideo });

    renderEditPage(await createStoreLoggedInAs('bob'));

    expect(await screen.findByText('You can only edit your own videos.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Save' })).not.toBeInTheDocument();
  });

  // ----- The owner edits the video -----

  it('shows a form with the current info of the video', async () => {
    mockedGet.mockResolvedValue({ data: annaVideo });

    renderEditPage(await createStoreLoggedInAs('anna'));

    expect(await screen.findByRole('heading', { name: 'Edit video' })).toBeInTheDocument();
    expect(screen.getByLabelText('Title')).toHaveValue('My cat');
    expect(screen.getByLabelText('Description')).toHaveValue('My cat playing');
    expect(screen.getByLabelText('Category')).toHaveValue('Animals');
    expect(screen.getByLabelText('Tags (separated by commas)')).toHaveValue('cat, funny');
    expect(screen.getByRole('button', { name: 'Save' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Cancel' })).toHaveAttribute('href', '/videos/7');
  });

  it('shows an empty category field when the video has no category', async () => {
    mockedGet.mockResolvedValue({ data: { ...annaVideo, category: null } });

    renderEditPage(await createStoreLoggedInAs('anna'));

    expect(await screen.findByLabelText('Category')).toHaveValue('');
  });

  it('saves the changes with the session and goes back to the video page', async () => {
    mockedGet.mockResolvedValue({ data: annaVideo });
    mockedPut.mockResolvedValue({ data: { ...annaVideo, title: 'My funny cat' } });
    renderEditPage(await createStoreLoggedInAs('anna'));

    await userEvent.clear(await screen.findByLabelText('Title'));
    await userEvent.type(screen.getByLabelText('Title'), 'My funny cat');
    await userEvent.clear(screen.getByLabelText('Tags (separated by commas)'));
    await userEvent.type(screen.getByLabelText('Tags (separated by commas)'), 'cat,  jump , ');
    await userEvent.click(screen.getByRole('button', { name: 'Save' }));

    expect(mockedPut).toHaveBeenCalledWith(
      'other/videos/7',
      { title: 'My funny cat', description: 'My cat playing', category: 'Animals', tags: ['cat', 'jump'] },
      { withCredentials: true }
    );
    expect(await screen.findByText('Fake video page')).toBeInTheDocument();
  });

  it('shows an error and stays on the page when the save fails', async () => {
    mockedGet.mockResolvedValue({ data: annaVideo });
    mockedPut.mockRejectedValue({ isAxiosError: true, response: { status: 400 } });
    renderEditPage(await createStoreLoggedInAs('anna'));

    await userEvent.click(await screen.findByRole('button', { name: 'Save' }));

    expect(await screen.findByText('Could not save the changes.')).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Edit video' })).toBeInTheDocument();
  });
});
