import axios from 'axios';
import { FormEvent, useEffect, useState } from 'react';
import type { ReactNode } from 'react';
import { Link, useLocation } from 'react-router-dom';
import type { VideoComment } from '../api/VideoComment';
import { useAppSelector } from '../store/hooks';
import { getEnv } from '../utils/Env';
import CommentList from './CommentList';
import FormField from './FormField';

interface CommentsSectionProps {
  videoId: string;
}

type CommentsStatus = 'loading' | 'success' | 'error';

// PG-38: the comments of a video and, for a logged user, the form to write a new one
function CommentsSection({ videoId }: CommentsSectionProps) {
  const location = useLocation();
  const user = useAppSelector((state) => state.auth.user);
  const commentsUrl = getEnv().API_BASE_URL + '/videos/' + videoId + '/comments';

  const [comments, setComments] = useState<VideoComment[]>([]);
  const [status, setStatus] = useState<CommentsStatus>('loading');
  const [newText, setNewText] = useState('');
  const [formMessage, setFormMessage] = useState('');

  const [replyingTo, setReplyingTo] = useState<VideoComment | null>(null);
  const [replyText, setReplyText] = useState('');
  const [replyMessage, setReplyMessage] = useState('');

  useEffect(() => {
    // Ignore the answer of a previous video (or of an unmounted page)
    let cancelled = false;

    async function loadComments() {
      setStatus('loading');

      try {
        const response = await axios.get<VideoComment[]>(commentsUrl);
        if (!cancelled) {
          setComments(response.data);
          setStatus('success');
        }
      } catch {
        if (!cancelled) {
          setStatus('error');
        }
      }
    }

    void loadComments();
    return () => {
      cancelled = true;
    };
  }, [commentsUrl]);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    if (newText.trim() === '') {
      setFormMessage('Write something before sending.');
      return;
    }

    try {
      const response = await axios.post<VideoComment>(commentsUrl, { text: newText }, { withCredentials: true });
      // The newest comment goes first
      setComments([response.data, ...comments]);
      setNewText('');
      setFormMessage('');
    } catch {
      setFormMessage('Could not send the comment.');
    }
  }

  async function handleReplySubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    if (replyingTo === null) {
      return;
    }
    if (replyText.trim() === '') {
      setReplyMessage('Write something before sending.');
      return;
    }

    const repliedCommentId = replyingTo.id;
    try {
      const response = await axios.post<VideoComment>(
        getEnv().API_BASE_URL + '/comments/' + repliedCommentId + '/replies',
        { text: replyText },
        { withCredentials: true }
      );
      const newReply = response.data;
      setComments(
        comments.map((comment) =>
          comment.id === repliedCommentId ? { ...comment, replies: [...comment.replies, newReply] } : comment
        )
      );
      handleReplyCancel();
    } catch {
      setReplyMessage('Could not send the reply.');
    }
  }

  function handleReplyClick(comment: VideoComment) {
    setReplyingTo(comment);
    setReplyText('');
    setReplyMessage('');
  }

  function handleReplyCancel() {
    setReplyingTo(null);
    setReplyText('');
    setReplyMessage('');
  }

  let list: ReactNode;
  if (status === 'loading') {
    list = <p>Loading comments...</p>;
  } else if (status === 'error') {
    list = <p>Could not load the comments.</p>;
  } else {
    // no onReply = no Reply buttons, so visitors dont see them
    const onReply = user === null ? undefined : handleReplyClick;
    list = <CommentList comments={comments} onReply={onReply} />;
  }

  let writeArea: ReactNode;
  if (user === null) {
    // After the login, LoginPage sends the user back to this page
    writeArea = (
      <Link to="/login" state={{ from: location.pathname }}>
        Log in to comment
      </Link>
    );
  } else {
    writeArea = (
      <form onSubmit={handleSubmit} noValidate>
        <FormField label="Write a comment" type="textarea" value={newText} onChange={setNewText} />
        {formMessage !== '' && <p className="text-danger">{formMessage}</p>}
        <button type="submit" className="btn btn-primary">
          Comment
        </button>
      </form>
    );
  }

  let replyArea: ReactNode = null;
  if (replyingTo !== null) {
    replyArea = (
      <form onSubmit={handleReplySubmit} noValidate>
        <p>Replying to {replyingTo.author}</p>
        <FormField label="Write a reply" type="textarea" value={replyText} onChange={setReplyText} />
        {replyMessage !== '' && <p className="text-danger">{replyMessage}</p>}
        <button type="submit" className="btn btn-primary me-2">
          Send reply
        </button>
        <button type="button" className="btn btn-secondary" onClick={handleReplyCancel}>
          Cancel
        </button>
      </form>
    );
  }

  return (
    <section className="mt-4">
      <h2>Comments</h2>
      {writeArea}
      {replyArea}
      {list}
    </section>
  );
}

export default CommentsSection;
