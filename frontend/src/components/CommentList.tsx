import type { VideoComment } from '../api/VideoComment';
import { formatCommentDate } from '../utils/formatCommentDate';

interface CommentListProps {
  comments: VideoComment[];
}

// The comments of a video: author, date and text of each one
function CommentList({ comments }: CommentListProps) {
  if (comments.length === 0) {
    return <p>No comments yet.</p>;
  }

  return (
    <ul className="list-unstyled">
      {comments.map((comment) => (
        <li key={comment.id} className="mb-3">
          <strong>{comment.author}</strong>{' '}
          <time dateTime={comment.createdAt} className="text-muted">
            {formatCommentDate(comment.createdAt)}
          </time>
          <p className="mb-0">{comment.text}</p>
        </li>
      ))}
    </ul>
  );
}

export default CommentList;
