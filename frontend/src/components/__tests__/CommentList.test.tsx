import { render, screen, within } from '@testing-library/react';
import CommentList from '../CommentList';

const comments = [
  { id: 2, text: 'Second comment', author: 'bob', createdAt: '2026-11-28T21:00:00' },
  { id: 1, text: 'First comment', author: 'anna', createdAt: '2026-11-28T20:05:00' },
];

describe('CommentList', () => {
  it('shows one item for each comment, in the same order', () => {
    render(<CommentList comments={comments} />);

    const items = screen.getAllByRole('listitem');
    expect(items).toHaveLength(2);
    expect(within(items[0]).getByText('Second comment')).toBeInTheDocument();
    expect(within(items[1]).getByText('First comment')).toBeInTheDocument();
  });

  it('shows the author and the date of each comment', () => {
    render(<CommentList comments={comments} />);

    const firstItem = screen.getAllByRole('listitem')[1];
    expect(within(firstItem).getByText('anna')).toBeInTheDocument();
    expect(within(firstItem).getByText('28/11/2026 20:05')).toBeInTheDocument();
  });

  it('shows a message when there are no comments', () => {
    render(<CommentList comments={[]} />);

    expect(screen.getByText('No comments yet.')).toBeInTheDocument();
    expect(screen.queryByRole('list')).not.toBeInTheDocument();
  });
});
