// One comment as GET /api/videos/{id}/comments returns it (CommentResponse in the backend).
// createdAt is a date and time as text, for example "2026-11-28T20:05:00".
export interface VideoComment {
  id: number;
  text: string;
  author: string;
  createdAt: string;
}
