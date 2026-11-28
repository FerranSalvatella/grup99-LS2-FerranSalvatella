import { buildMediaUrl } from '../utils/buildMediaUrl';
import { thumbnailSource } from '../utils/thumbnailSource';

interface VideoPlayerProps {
  title: string;
  videoUrl: string;
  thumbnailUrl: string | null;
}

// The HTML video player. The thumbnail (or the default image) is shown (poster) until the user presses play.
function VideoPlayer({ title, videoUrl, thumbnailUrl }: VideoPlayerProps) {
  return (
    <video
      controls
      className="w-100"
      aria-label={title}
      src={buildMediaUrl(videoUrl)}
      poster={thumbnailSource(thumbnailUrl)}
    >
      Your browser cannot play this video.
    </video>
  );
}

export default VideoPlayer;
