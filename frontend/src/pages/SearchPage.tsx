import axios from 'axios';
import { useEffect, useState } from 'react';
import type { ReactNode } from 'react';
import { useSearchParams } from 'react-router-dom';
import VideoCardGrid from '../components/VideoCardGrid';
import type { VideoSummary } from '../store/videosSlice';
import { getEnv } from '../utils/Env';

const MAX_RESULTS = 100;

type SearchStatus = 'loading' | 'success' | 'error';

// PG-36: show the videos found for the text of the url (/search?q=text)
function SearchPage() {
  const [searchParams] = useSearchParams();
  const text = searchParams.get('q') ?? '';

  const [videos, setVideos] = useState<VideoSummary[]>([]);
  const [status, setStatus] = useState<SearchStatus>('loading');

  useEffect(() => {
    // Ignore the answer of a previous search (or of an unmounted page)
    let cancelled = false;

    async function searchVideos() {
      setStatus('loading');

      try {
        const response = await axios.get<VideoSummary[]>(getEnv().API_BASE_URL + '/videos', {
          params: { search: text, page: 0, size: MAX_RESULTS },
        });
        if (!cancelled) {
          setVideos(response.data);
          setStatus('success');
        }
      } catch {
        if (!cancelled) {
          setStatus('error');
        }
      }
    }

    void searchVideos();
    return () => {
      cancelled = true;
    };
  }, [text]);

  let content: ReactNode;
  if (status === 'loading') {
    content = <p>Searching...</p>;
  } else if (status === 'error') {
    content = <p>Could not search the videos.</p>;
  } else if (videos.length === 0) {
    content = <p>No videos found</p>;
  } else {
    content = <VideoCardGrid videos={videos} />;
  }

  return (
    <main className="container py-4">
      <h1>Results for "{text}"</h1>
      {content}
    </main>
  );
}

export default SearchPage;
