import type { Profile } from '../api/Profile';

interface ProfileCardProps {
  profile: Profile;
}

// Shows the avatar, the name and the description of a user.
// Without avatar it shows the first letter of the name in a circle.
function ProfileCard({ profile }: ProfileCardProps) {
  const avatarName = 'Avatar of ' + profile.username;
  const hasAvatar = profile.avatarUrl !== null && profile.avatarUrl !== '';
  const hasDescription = profile.description !== null && profile.description !== '';

  return (
    <section className="d-flex align-items-center gap-3">
      {hasAvatar ? (
        <img src={profile.avatarUrl ?? ''} alt={avatarName} className="rounded-circle" width={96} height={96} />
      ) : (
        <div
          role="img"
          aria-label={avatarName}
          className="rounded-circle bg-secondary text-white d-flex align-items-center justify-content-center fs-1"
          style={{ width: 96, height: 96 }}
        >
          {profile.username.charAt(0).toUpperCase()}
        </div>
      )}
      <div>
        <h1>{profile.username}</h1>
        <p>{hasDescription ? profile.description : 'This user has no description yet.'}</p>
      </div>
    </section>
  );
}

export default ProfileCard;
