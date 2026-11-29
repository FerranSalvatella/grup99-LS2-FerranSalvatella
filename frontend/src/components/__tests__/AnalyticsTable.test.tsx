import { render, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import type { VideoStats } from '../../api/VideoStats';
import AnalyticsTable from '../AnalyticsTable';

const catStats: VideoStats = { videoId: 3, title: 'My cat', views: 120, comments: 4, likes: 7 };
const dogStats: VideoStats = { videoId: 8, title: 'My dog', views: 5, comments: 0, likes: 1 };

function renderTable(stats: VideoStats[]) {
  render(
    <MemoryRouter>
      <AnalyticsTable stats={stats} />
    </MemoryRouter>
  );
}

// The texts of the cells of one row, from left to right
function textsOfTheCells(row: HTMLElement) {
  const cells = within(row).getAllByRole('cell');
  return cells.map((cell) => cell.textContent);
}

describe('AnalyticsTable', () => {
  it('shows the names of the columns', () => {
    renderTable([catStats]);

    expect(screen.getByRole('columnheader', { name: 'Video' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Views' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Comments' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Likes' })).toBeInTheDocument();
  });

  it('shows one row per video with its views, comments and likes', () => {
    renderTable([dogStats, catStats]);

    const rows = screen.getAllByRole('row');
    // The first row is the one with the names of the columns
    expect(rows).toHaveLength(3);
    expect(textsOfTheCells(rows[1])).toEqual(['My dog', '5', '0', '1']);
    expect(textsOfTheCells(rows[2])).toEqual(['My cat', '120', '4', '7']);
  });

  it('shows the title of each video as a link to the video', () => {
    renderTable([catStats]);

    expect(screen.getByRole('link', { name: 'My cat' })).toHaveAttribute('href', '/videos/3');
  });
});
