// The text shown next to a comment: "1 like", "0 likes", "3 likes"
export function formatLikes(likeCount: number): string {
  if (likeCount === 1) {
    return '1 like';
  }
  return likeCount + ' likes';
}
