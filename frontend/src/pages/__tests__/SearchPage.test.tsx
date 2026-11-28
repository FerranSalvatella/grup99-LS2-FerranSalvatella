import { render, screen } from '@testing-library/react';
import axios from 'axios';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import SearchPage from '../SearchPage';

jest.mock('axios', () => ({
  __esModule: true,
  default: { get: jest.fn() },
}));
const mockedGet = axios.get as jest.Mock;

const pianoVideos = [
  { id: 1, title: 'Relaxing piano music', thumbnailUrl: '/media/1.webp', duration: 65 },
  { id: 2, title: 'Piano for beginners', thumbnailUrl: null, duration: 30 },
];

function renderSearchPageAt(url: string) {
  render(
    <MemoryRouter initialEntries={[url]}>
      <Routes>
        <Route path="/search" element={<SearchPage />} />
      </Routes>
    </MemoryRouter>
  );
}

describe('SearchPage', () => {
  beforeEach(() => {
    mockedGet.mockReset();
  });

  it('asks the API for the text of the url (up to 100 results)', async () => {
    mockedGet.mockResolvedValue({ data: pianoVideos });

    renderSearchPageAt('/search?q=piano+music');
    await screen.findByText('Relaxing piano music');

    // In the tests API_BASE_URL is "other" (see jest.setup.ts)
    expect(mockedGet).toHaveBeenCalledWith('other/videos', {
      params: { search: 'piano music', page: 0, size: 100 },
    });
  });

  it('shows what was searched as the title', async () => {
    mockedGet.mockResolvedValue({ data: pianoVideos });

    renderSearchPageAt('/search?q=piano');

    expect(screen.getByRole('heading', { name: 'Results for "piano"' })).toBeInTheDocument();
    await screen.findByText('Relaxing piano music');
  });

  it('shows a message while searching', () => {
    mockedGet.mockReturnValue(new Promise(() => {}));

    renderSearchPageAt('/search?q=piano');

    expect(screen.getByText('Searching...')).toBeInTheDocument();
  });

  it('shows the results in the video grid', async () => {
    mockedGet.mockResolvedValue({ data: pianoVideos });

    renderSearchPageAt('/search?q=piano');

    expect(await screen.findByText('Relaxing piano music')).toBeInTheDocument();
    expect(screen.getByText('Piano for beginners')).toBeInTheDocument();
    expect(screen.getAllByRole('link')).toHaveLength(2);
  });

  it('shows "No videos found" when nothing matches', async () => {
    mockedGet.mockResolvedValue({ data: [] });

    renderSearchPageAt('/search?q=football');

    expect(await screen.findByText('No videos found')).toBeInTheDocument();
  });

  it('shows a message when the API fails', async () => {
    mockedGet.mockRejectedValue(new Error('Network Error'));

    renderSearchPageAt('/search?q=piano');

    expect(await screen.findByText('Could not search the videos.')).toBeInTheDocument();
  });
});
