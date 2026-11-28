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

  let list: ReactNode;
  if (status === 'loading') {
    list = <p>Loading comments...</p>;
  } else if (status === 'error') {
    list = <p>Could not load the comments.</p>;
  } else {
    list = <CommentList comments={comments} />;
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

  return (
    <section className="mt-4">
      <h2>Comments</h2>
      {writeArea}
      {list}
    </section>
  );
}

export default CommentsSection;
