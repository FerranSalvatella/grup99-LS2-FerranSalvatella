// One video with all its information, as GET /api/videos/{id} returns it (VideoDetailResponse in the backend)
export interface VideoDetails {
  id: number;
  title: string;
  description: string;
  author: string;
  tags: string[];
  videoUrl: string;
  // null for uploaded videos without thumbnail
  thumbnailUrl: string | null;
  duration: number;
  // Can be empty (null) for uploaded videos; the owner can change it (PG-42)
  category: string | null;
}
