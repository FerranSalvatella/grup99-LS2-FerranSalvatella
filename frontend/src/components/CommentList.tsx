import type { VideoComment } from '../api/VideoComment';
import { formatCommentDate } from '../utils/formatCommentDate';
import { formatLikes } from '../utils/formatLikes';

interface CommentListProps {
  comments: VideoComment[];
  // Optional (PG-43): when it is given, every comment and reply has a "Reply" button.
  // It always receives the first comment of the thread, because all the replies go under it.
  onReply?: (comment: VideoComment) => void;
  // Optional (PG-44): when it is given, every comment and reply has a "Like" button.
  // It receives the comment (or reply) that was clicked.
  onLike?: (comment: VideoComment) => void;
}

interface CommentItemProps {
  comment: VideoComment;
  thread: VideoComment;
  onReply?: (comment: VideoComment) => void;
  onLike?: (comment: VideoComment) => void;
}

// Author, date and text of one comment, and its "Reply" button
function CommentItem({ comment, thread, onReply, onLike }: CommentItemProps) {
  return (
    <>
      <strong>{comment.author}</strong>{' '}
      <time dateTime={comment.createdAt} className="text-muted">
        {formatCommentDate(comment.createdAt)}
      </time>
      <p className="mb-1">{comment.text}</p>
      <span className="text-muted me-2">{formatLikes(comment.likeCount)}</span>
      {onLike !== undefined && (
        <button
          type="button"
          className={comment.likedByMe ? 'btn btn-primary btn-sm me-2' : 'btn btn-outline-primary btn-sm me-2'}
          aria-pressed={comment.likedByMe}
          onClick={() => onLike(comment)}
        >
          Like
        </button>
      )}
      {onReply !== undefined && (
        <button type="button" className="btn btn-link btn-sm p-0" onClick={() => onReply(thread)}>
          Reply
        </button>
      )}
    </>
  );
}

// The comments of a video, each one with its replies under it, a bit to the right
function CommentList({ comments, onReply, onLike }: CommentListProps) {
  if (comments.length === 0) {
    return <p>No comments yet.</p>;
  }

  return (
    <ul className="list-unstyled">
      {comments.map((comment) => (
        <li key={comment.id} className="mb-3">
          <CommentItem comment={comment} thread={comment} onReply={onReply} onLike={onLike} />
          {comment.replies.length > 0 && (
            <ul className="list-unstyled ms-4 mt-2" aria-label={'Replies to ' + comment.author}>
              {comment.replies.map((reply) => (
                <li key={reply.id} className="mb-2">
                  <CommentItem comment={reply} thread={comment} onReply={onReply} onLike={onLike} />
                </li>
              ))}
            </ul>
          )}
        </li>
      ))}
    </ul>
  );
}

export default CommentList;
