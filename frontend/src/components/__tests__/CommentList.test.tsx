import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import CommentList from '../CommentList';

const bobComment = {
  id: 2,
  text: 'Second comment',
  author: 'bob',
  createdAt: '2026-11-28T21:00:00',
  likeCount: 2,
  likedByMe: true,
  replies: [
    {
      id: 3,
      text: 'A reply',
      author: 'anna',
      createdAt: '2026-11-28T21:30:00',
      replies: [],
      likeCount: 0,
      likedByMe: false,
    },
    {
      id: 4,
      text: 'Another reply',
      author: 'carl',
      createdAt: '2026-11-28T21:45:00',
      replies: [],
      likeCount: 0,
      likedByMe: false,
    },
  ],
};
const annaComment = {
  id: 1,
  text: 'First comment',
  author: 'anna',
  createdAt: '2026-11-28T20:05:00',
  replies: [],
  likeCount: 0,
  likedByMe: false,
};
const comments = [bobComment, annaComment];

describe('CommentList', () => {
  it('shows each comment in the same order', () => {
    render(<CommentList comments={comments} />);

    const texts = screen.getAllByText(/comment$/).map((element) => element.textContent);
    expect(texts).toEqual(['Second comment', 'First comment']);
  });

  it('shows the author and the date of each comment', () => {
    render(<CommentList comments={[annaComment]} />);

    expect(screen.getByText('anna')).toBeInTheDocument();
    expect(screen.getByText('28/11/2026 20:05')).toBeInTheDocument();
  });

  it('shows a message when there are no comments', () => {
    render(<CommentList comments={[]} />);

    expect(screen.getByText('No comments yet.')).toBeInTheDocument();
    expect(screen.queryByRole('list')).not.toBeInTheDocument();
  });

  // ----- Replies (PG-43) -----

  it('shows the replies of a comment under it, in their order', () => {
    render(<CommentList comments={comments} />);

    const replies = screen.getByRole('list', { name: 'Replies to bob' });
    const items = within(replies).getAllByRole('listitem');
    expect(items).toHaveLength(2);
    expect(within(items[0]).getByText('A reply')).toBeInTheDocument();
    expect(within(items[1]).getByText('Another reply')).toBeInTheDocument();
  });

  it('shows no replies list for a comment without replies', () => {
    render(<CommentList comments={[annaComment]} />);

    expect(screen.queryByRole('list', { name: 'Replies to anna' })).not.toBeInTheDocument();
  });

  it('shows no "Reply" buttons when onReply is not given', () => {
    render(<CommentList comments={comments} />);

    expect(screen.queryByRole('button', { name: 'Reply' })).not.toBeInTheDocument();
  });

  it('shows a "Reply" button for every comment and reply when onReply is given', () => {
    render(<CommentList comments={comments} onReply={() => {}} />);

    // 2 comments + 2 replies
    expect(screen.getAllByRole('button', { name: 'Reply' })).toHaveLength(4);
  });

  it('gives the comment when its "Reply" button is clicked', async () => {
    const onReply = jest.fn();
    render(<CommentList comments={comments} onReply={onReply} />);

    await userEvent.click(screen.getAllByRole('button', { name: 'Reply' })[3]);

    expect(onReply).toHaveBeenCalledWith(annaComment);
  });

  it('gives the first comment of the thread when the "Reply" of a reply is clicked', async () => {
    const onReply = jest.fn();
    render(<CommentList comments={comments} onReply={onReply} />);

    const replies = screen.getByRole('list', { name: 'Replies to bob' });
    await userEvent.click(within(replies).getAllByRole('button', { name: 'Reply' })[1]);

    expect(onReply).toHaveBeenCalledWith(bobComment);
  });

  // ----- Likes (PG-44) -----

  it('shows the number of likes of each comment and reply', () => {
    render(<CommentList comments={comments} />);

    expect(screen.getByText('2 likes')).toBeInTheDocument();
    // annaComment and the two replies have 0 likes
    expect(screen.getAllByText('0 likes')).toHaveLength(3);
  });

  it('shows no "Like" buttons when onLike is not given', () => {
    render(<CommentList comments={comments} />);

    expect(screen.queryByRole('button', { name: 'Like' })).not.toBeInTheDocument();
  });

  it('shows a "Like" button for every comment and reply, pressed when I like it', () => {
    render(<CommentList comments={comments} onLike={() => {}} />);

    const likeButtons = screen.getAllByRole('button', { name: 'Like' });
    expect(likeButtons).toHaveLength(4);
    // bobComment is liked by me, the others are not
    expect(likeButtons[0]).toHaveAttribute('aria-pressed', 'true');
    expect(likeButtons[1]).toHaveAttribute('aria-pressed', 'false');
  });

  it('gives the clicked comment or reply to onLike', async () => {
    const onLike = jest.fn();
    render(<CommentList comments={comments} onLike={onLike} />);

    const replies = screen.getByRole('list', { name: 'Replies to bob' });
    await userEvent.click(within(replies).getAllByRole('button', { name: 'Like' })[0]);

    expect(onLike).toHaveBeenCalledWith(bobComment.replies[0]);
  });
});
