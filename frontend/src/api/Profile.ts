// Public profile of a user, as GET /api/users/{username} returns it (ProfileResponse in the backend).
// description and avatarUrl can be empty (null) for a new user.
export interface Profile {
  username: string;
  description: string | null;
  avatarUrl: string | null;
}

// Data sent to PUT /api/users/{username} (ProfileUpdateRequest in the backend)
export interface ProfileChanges {
  description: string;
  avatarUrl: string;
}
