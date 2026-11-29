// One comment as GET /api/videos/{id}/comments returns it (CommentResponse in the backend).
// createdAt is a date and time as text, for example "2026-11-28T20:05:00".
// replies (PG-43): the answers to this comment, oldest first. A reply has no replies of its own.
export interface VideoComment {
  id: number;
  text: string;
  author: string;
  createdAt: string;
  replies: VideoComment[];
  // PG-44: number of likes, and if the logged user likes it (always false for a visitor)
  likeCount: number;
  likedByMe: boolean;
}
