import type { VideoSummary } from '../store/videosSlice';
import Reveal from './Reveal';
import VideoCard from './VideoCard';

interface VideoCardGridProps {
  videos: VideoSummary[];
}

// A responsive grid of video cards (the same layout as the home page)
function VideoCardGrid({ videos }: VideoCardGridProps) {
  return (
    <div className="row g-4">
      {videos.map((video, index) => (
        <div className="col-6 col-md-4 col-lg-3" key={video.id}>
          <Reveal order={index}>
            <VideoCard video={video} />
          </Reveal>
        </div>
      ))}
    </div>
  );
}

export default VideoCardGrid;
