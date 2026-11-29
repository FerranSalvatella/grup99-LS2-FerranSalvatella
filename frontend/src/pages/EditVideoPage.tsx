import axios from 'axios';
import { FormEvent, useEffect, useState } from 'react';
import type { ReactNode } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import type { VideoDetails } from '../api/VideoDetails';
import type { VideoUpdate } from '../api/VideoUpdate';
import FormField from '../components/FormField';
import { useAppSelector } from '../store/hooks';
import { getEnv } from '../utils/Env';
import { tagsToText, textToTags } from '../utils/tagsText';

type EditVideoPageStatus = 'loading' | 'success' | 'notFound' | 'error';

function EditVideoPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const loggedUser = useAppSelector((state) => state.auth.user);

  const [video, setVideo] = useState<VideoDetails | null>(null);
  const [status, setStatus] = useState<EditVideoPageStatus>('loading');

  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [category, setCategory] = useState('');
  const [tagsText, setTagsText] = useState('');
  const [saveFailed, setSaveFailed] = useState(false);

  useEffect(() => {
    let cancelled = false;

    async function loadVideo() {
      setVideo(null);
      setStatus('loading');

      try {
        const response = await axios.get<VideoDetails>(getEnv().API_BASE_URL + '/videos/' + id);
        if (!cancelled) {
          const loadedVideo = response.data;
          setVideo(loadedVideo);
          setTitle(loadedVideo.title);
          setDescription(loadedVideo.description);
          setCategory(loadedVideo.category ?? '');
          setTagsText(tagsToText(loadedVideo.tags));
          setStatus('success');
        }
      } catch (error) {
        if (!cancelled) {
          if (axios.isAxiosError(error) && error.response?.status === 404) {
            setStatus('notFound');
          } else {
            setStatus('error');
          }
        }
      }
    }

    void loadVideo();
    return () => {
      cancelled = true;
    };
  }, [id]);

  async function handleSave(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    const changes: VideoUpdate = { title, description, category, tags: textToTags(tagsText) };
    try {
      await axios.put(getEnv().API_BASE_URL + '/videos/' + id, changes, { withCredentials: true });
      navigate('/videos/' + id);
    } catch {
      setSaveFailed(true);
    }
  }

  let content: ReactNode;
  if (status === 'loading') {
    content = <p>Loading video...</p>;
  } else if (status === 'notFound') {
    content = <p>Video not found.</p>;
  } else if (status === 'error') {
    content = <p>Could not load the video.</p>;
  } else if (video !== null && (loggedUser === null || loggedUser.username !== video.author)) {
    content = <p>You can only edit your own videos.</p>;
  } else {
    content = (
      <form onSubmit={handleSave}>
        <h1>Edit video</h1>
        <FormField label="Title" type="text" value={title} onChange={setTitle} />
        <FormField label="Description" type="textarea" value={description} onChange={setDescription} />
        <FormField label="Category" type="text" value={category} onChange={setCategory} />
        <FormField label="Tags (separated by commas)" type="text" value={tagsText} onChange={setTagsText} />
        {saveFailed && <p className="text-danger">Could not save the changes.</p>}
        <button type="submit" className="btn btn-primary me-2">
          Save
        </button>
        <Link to={'/videos/' + id} className="btn btn-secondary">
          Cancel
        </Link>
      </form>
    );
  }

  return <main className="container py-4">{content}</main>;
}

export default EditVideoPage;
