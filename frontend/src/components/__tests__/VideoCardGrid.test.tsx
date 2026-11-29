import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import VideoCardGrid from '../VideoCardGrid';

const videos = [
  { id: 1, title: 'Relaxing piano music', thumbnailUrl: '/media/1.webp', duration: 65 },
  { id: 2, title: 'Piano for beginners', thumbnailUrl: null, duration: 30 },
];

describe('VideoCardGrid', () => {
  it('shows one card for each video', () => {
    render(<VideoCardGrid videos={videos} />, { wrapper: MemoryRouter });

    expect(screen.getAllByRole('link')).toHaveLength(2);
    expect(screen.getByText('Relaxing piano music')).toBeInTheDocument();
    expect(screen.getByText('Piano for beginners')).toBeInTheDocument();
  });

  it('shows nothing when there are no videos', () => {
    render(<VideoCardGrid videos={[]} />, { wrapper: MemoryRouter });

    expect(screen.queryAllByRole('link')).toHaveLength(0);
  });
});
