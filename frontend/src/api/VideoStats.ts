// Stats of one video of the logged user, as GET /api/users/me/analytics returns them (VideoStatsResponse in the backend).
// comments counts the replies too; likes are the likes of all the comments and replies of the video.
export interface VideoStats {
  videoId: number;
  title: string;
  views: number;
  comments: number;
  likes: number;
}
