import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import axios from 'axios';
import { Provider } from 'react-redux';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { logIn } from '../../store/authSlice';
import { setupStore } from '../../store/store';
import ProfilePage from '../ProfilePage';

// Fake axios: the tests decide what the API answers.
// isAxiosError works like the real one: it checks the isAxiosError flag of the error.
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

const annaProfile = {
  username: 'anna',
  description: 'I like cooking videos',
  avatarUrl: 'https://example.com/anna.png',
};

function renderProfilePageAt(url: string, store = setupStore()) {
  render(
    <Provider store={store}>
      <MemoryRouter initialEntries={[url]}>
        <Routes>
          <Route path="/users/:username" element={<ProfilePage />} />
        </Routes>
      </MemoryRouter>
    </Provider>
  );
}

// A store with somebody logged in (like after a right login)
async function createStoreLoggedInAs(username: string) {
  mockedPost.mockResolvedValue({ data: { id: 1, username: username, email: username + '@example.com' } });
  const store = setupStore();
  await store.dispatch(logIn({ email: username + '@example.com', password: 'secret123' }));
  return store;
}

async function openTheEditForm() {
  await userEvent.click(await screen.findByRole('button', { name: 'Edit profile' }));
}

describe('ProfilePage', () => {
  beforeEach(() => {
    mockedGet.mockReset();
    mockedPost.mockReset();
    mockedPut.mockReset();
  });

  // ----- Loading the profile -----

  it('asks the API for the profile of the url', async () => {
    mockedGet.mockResolvedValue({ data: annaProfile });

    renderProfilePageAt('/users/anna');
    await screen.findByRole('heading', { name: 'anna' });

    // In the tests API_BASE_URL is "other" (see jest.setup.ts)
    expect(mockedGet).toHaveBeenCalledWith('other/users/anna');
  });

  it('shows a loading message while the profile arrives', () => {
    mockedGet.mockReturnValue(new Promise(() => {}));

    renderProfilePageAt('/users/anna');

    expect(screen.getByText('Loading profile...')).toBeInTheDocument();
  });

  it('shows the avatar, the name and the description', async () => {
    mockedGet.mockResolvedValue({ data: annaProfile });

    renderProfilePageAt('/users/anna');

    expect(await screen.findByRole('heading', { name: 'anna' })).toBeInTheDocument();
    expect(screen.getByText('I like cooking videos')).toBeInTheDocument();
    expect(screen.getByRole('img', { name: 'Avatar of anna' })).toBeInTheDocument();
  });

  it('shows a message when the user does not exist', async () => {
    mockedGet.mockRejectedValue({ isAxiosError: true, response: { status: 404 } });

    renderProfilePageAt('/users/nobody');

    expect(await screen.findByText('User not found.')).toBeInTheDocument();
  });

  it('shows a message when the API fails', async () => {
    mockedGet.mockRejectedValue(new Error('Network Error'));

    renderProfilePageAt('/users/anna');

    expect(await screen.findByText('Could not load the profile.')).toBeInTheDocument();
  });

  // ----- Who sees the edit button -----

  it('does not show the edit button to a visitor', async () => {
    mockedGet.mockResolvedValue({ data: annaProfile });

    renderProfilePageAt('/users/anna');
    await screen.findByRole('heading', { name: 'anna' });

    expect(screen.queryByRole('button', { name: 'Edit profile' })).not.toBeInTheDocument();
  });

  it('does not show the edit button on the profile of another user', async () => {
    const bobStore = await createStoreLoggedInAs('bob');
    mockedGet.mockResolvedValue({ data: annaProfile });

    renderProfilePageAt('/users/anna', bobStore);
    await screen.findByRole('heading', { name: 'anna' });

    expect(screen.queryByRole('button', { name: 'Edit profile' })).not.toBeInTheDocument();
  });

  it('shows the edit button on my own profile', async () => {
    const annaStore = await createStoreLoggedInAs('anna');
    mockedGet.mockResolvedValue({ data: annaProfile });

    renderProfilePageAt('/users/anna', annaStore);

    expect(await screen.findByRole('button', { name: 'Edit profile' })).toBeInTheDocument();
  });

  // ----- Editing my profile -----

  it('opens a form with my current description and avatar', async () => {
    const annaStore = await createStoreLoggedInAs('anna');
    mockedGet.mockResolvedValue({ data: annaProfile });
    renderProfilePageAt('/users/anna', annaStore);

    await openTheEditForm();

    expect(screen.getByLabelText('Description')).toHaveValue('I like cooking videos');
    expect(screen.getByLabelText('Avatar URL')).toHaveValue('https://example.com/anna.png');
    expect(screen.getByRole('button', { name: 'Save' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Cancel' })).toBeInTheDocument();
  });

  it('opens the form with empty fields when the profile has no description or avatar', async () => {
    const annaStore = await createStoreLoggedInAs('anna');
    mockedGet.mockResolvedValue({ data: { username: 'anna', description: null, avatarUrl: null } });
    renderProfilePageAt('/users/anna', annaStore);

    await openTheEditForm();

    expect(screen.getByLabelText('Description')).toHaveValue('');
    expect(screen.getByLabelText('Avatar URL')).toHaveValue('');
  });

  it('saves the changes with my session and shows them at once', async () => {
    const annaStore = await createStoreLoggedInAs('anna');
    mockedGet.mockResolvedValue({ data: annaProfile });
    mockedPut.mockResolvedValue({
      data: { username: 'anna', description: 'Now I like music', avatarUrl: 'https://example.com/anna.png' },
    });
    renderProfilePageAt('/users/anna', annaStore);
    await openTheEditForm();

    await userEvent.clear(screen.getByLabelText('Description'));
    await userEvent.type(screen.getByLabelText('Description'), 'Now I like music');
    await userEvent.click(screen.getByRole('button', { name: 'Save' }));

    expect(mockedPut).toHaveBeenCalledWith(
      'other/users/anna',
      { description: 'Now I like music', avatarUrl: 'https://example.com/anna.png' },
      { withCredentials: true }
    );
    expect(await screen.findByText('Now I like music')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Save' })).not.toBeInTheDocument();
  });

  it('closes the form without saving when I cancel', async () => {
    const annaStore = await createStoreLoggedInAs('anna');
    mockedGet.mockResolvedValue({ data: annaProfile });
    renderProfilePageAt('/users/anna', annaStore);
    await openTheEditForm();

    await userEvent.click(screen.getByRole('button', { name: 'Cancel' }));

    expect(mockedPut).not.toHaveBeenCalled();
    expect(screen.queryByRole('button', { name: 'Save' })).not.toBeInTheDocument();
    expect(screen.getByText('I like cooking videos')).toBeInTheDocument();
  });

  it('shows an error and keeps the form open when the save fails', async () => {
    const annaStore = await createStoreLoggedInAs('anna');
    mockedGet.mockResolvedValue({ data: annaProfile });
    mockedPut.mockRejectedValue({ isAxiosError: true, response: { status: 400 } });
    renderProfilePageAt('/users/anna', annaStore);
    await openTheEditForm();

    await userEvent.click(screen.getByRole('button', { name: 'Save' }));

    expect(await screen.findByText('Could not save the profile.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Save' })).toBeInTheDocument();
  });
});
