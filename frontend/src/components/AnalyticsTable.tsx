import { Link } from 'react-router-dom';
import type { VideoStats } from '../api/VideoStats';

interface AnalyticsTableProps {
  stats: VideoStats[];
}

// PG-46: a table with one row per video: its title (a link to the video), views, comments and likes
function AnalyticsTable({ stats }: AnalyticsTableProps) {
  return (
    <table className="table">
      <thead>
        <tr>
          <th scope="col">Video</th>
          <th scope="col">Views</th>
          <th scope="col">Comments</th>
          <th scope="col">Likes</th>
        </tr>
      </thead>
      <tbody>
        {stats.map((videoStats) => (
          <tr key={videoStats.videoId}>
            <td>
              <Link to={'/videos/' + videoStats.videoId}>{videoStats.title}</Link>
            </td>
            <td>{videoStats.views}</td>
            <td>{videoStats.comments}</td>
            <td>{videoStats.likes}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

export default AnalyticsTable;
