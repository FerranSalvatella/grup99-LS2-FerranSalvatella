import axios from 'axios';
import { useEffect, useState } from 'react';
import type { ReactNode } from 'react';
import { Link } from 'react-router-dom';
import type { VideoStats } from '../api/VideoStats';
import AnalyticsTable from '../components/AnalyticsTable';
import { getEnv } from '../utils/Env';

type AnalyticsPageStatus = 'loading' | 'success' | 'error';

function AnalyticsPage() {
  const [stats, setStats] = useState<VideoStats[]>([]);
  const [status, setStatus] = useState<AnalyticsPageStatus>('loading');

  useEffect(() => {
    let cancelled = false;

    async function loadStats() {
      try {
        const response = await axios.get<VideoStats[]>(getEnv().API_BASE_URL + '/users/me/analytics', {
          withCredentials: true,
        });
        if (!cancelled) {
          setStats(response.data);
          setStatus('success');
        }
      } catch {
        if (!cancelled) {
          setStatus('error');
        }
      }
    }

    void loadStats();
    return () => {
      cancelled = true;
    };
  }, []);

  let totalViews = 0;
  let totalComments = 0;
  let totalLikes = 0;
  for (const videoStats of stats) {
    totalViews = totalViews + videoStats.views;
    totalComments = totalComments + videoStats.comments;
    totalLikes = totalLikes + videoStats.likes;
  }

  let content: ReactNode;
  if (status === 'loading') {
    content = <p>Loading analytics...</p>;
  } else if (status === 'error') {
    content = <p>Could not load the analytics.</p>;
  } else if (stats.length === 0) {
    content = (
      <>
        <p>You have no videos yet</p>
        <Link to="/upload">Upload a video</Link>
      </>
    );
  } else {
    content = (
      <>
        <p>Total views: {totalViews}</p>
        <p>Total comments: {totalComments}</p>
        <p>Total likes: {totalLikes}</p>
        <AnalyticsTable stats={stats} />
      </>
    );
  }

  return (
    <main className="container py-4">
      <h1>Analytics</h1>
      {content}
    </main>
  );
}

export default AnalyticsPage;
