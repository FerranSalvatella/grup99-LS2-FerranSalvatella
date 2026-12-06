import { render, screen } from '@testing-library/react';
import axios from 'axios';
import { MemoryRouter } from 'react-router-dom';
import AnalyticsPage from '../AnalyticsPage';

// Fake axios: the tests decide what the API answers
jest.mock('axios', () => ({
  __esModule: true,
  default: { get: jest.fn() },
}));
const mockedGet = axios.get as jest.Mock;

const myStats = [
  { videoId: 8, title: 'My dog', views: 5, comments: 0, likes: 1 },
  { videoId: 3, title: 'My cat', views: 120, comments: 4, likes: 7 },
];

// The page is private: App puts it inside RequireAuth, so here it is shown directly
function renderAnalyticsPage() {
  render(
    <MemoryRouter>
      <AnalyticsPage />
    </MemoryRouter>
  );
}

describe('AnalyticsPage', () => {
  beforeEach(() => {
    mockedGet.mockReset();
  });

  it('asks the backend for the stats of my videos with the session', async () => {
    mockedGet.mockResolvedValue({ data: myStats });

    renderAnalyticsPage();

    expect(await screen.findByRole('heading', { name: 'Analytics' })).toBeInTheDocument();
    // In the tests API_BASE_URL is "other" (see jest.setup.ts)
    expect(mockedGet).toHaveBeenCalledWith('other/users/me/analytics', { withCredentials: true });
  });

  it('shows a loading message while the stats arrive', () => {
    mockedGet.mockReturnValue(new Promise(() => {}));

    renderAnalyticsPage();

    expect(screen.getByText('Loading analytics...')).toBeInTheDocument();
  });

  it('shows a table with my videos and their views, comments and likes', async () => {
    mockedGet.mockResolvedValue({ data: myStats });

    renderAnalyticsPage();

    expect(await screen.findByRole('table')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'My dog' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'My cat' })).toBeInTheDocument();
    expect(screen.getAllByRole('row')).toHaveLength(3);
  });

  it('shows the totals of all my videos', async () => {
    mockedGet.mockResolvedValue({ data: myStats });

    renderAnalyticsPage();

    expect(await screen.findByText('Total views: 125')).toBeInTheDocument();
    expect(screen.getByText('Total comments: 4')).toBeInTheDocument();
    expect(screen.getByText('Total likes: 8')).toBeInTheDocument();
  });

  it('shows the totals above the table', async () => {
    mockedGet.mockResolvedValue({ data: myStats });

    renderAnalyticsPage();

    const totalViews = await screen.findByText('Total views: 125');
    const table = screen.getByRole('table');
    // DOCUMENT_POSITION_FOLLOWING: the table comes after the totals in the page
    expect(totalViews.compareDocumentPosition(table) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
  });

  it('shows a message and a link to upload when I have no videos', async () => {
    mockedGet.mockResolvedValue({ data: [] });

    renderAnalyticsPage();

    expect(await screen.findByText('You have no videos yet')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Upload a video' })).toHaveAttribute('href', '/upload');
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
    expect(screen.queryByText(/Total views/)).not.toBeInTheDocument();
  });

  it('shows an error when the stats cannot be loaded', async () => {
    mockedGet.mockRejectedValue(new Error('Network Error'));

    renderAnalyticsPage();

    expect(await screen.findByText('Could not load the analytics.')).toBeInTheDocument();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
  });
});
