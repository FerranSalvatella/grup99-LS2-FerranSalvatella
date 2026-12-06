// Data sent to PUT /api/videos/{id} to change the info of a video (VideoUpdateRequest in the backend)
export interface VideoUpdate {
  title: string;
  description: string;
  category: string;
  tags: string[];
}
