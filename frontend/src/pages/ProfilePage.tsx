import axios from 'axios';
import { FormEvent, useEffect, useState } from 'react';
import type { ReactNode } from 'react';
import { useParams } from 'react-router-dom';
import type { Profile, ProfileChanges } from '../api/Profile';
import FormField from '../components/FormField';
import ProfileCard from '../components/ProfileCard';
import { useAppSelector } from '../store/hooks';
import { getEnv } from '../utils/Env';

type ProfilePageStatus = 'loading' | 'success' | 'notFound' | 'error';

// PG-31: show the profile of a user. The owner can also edit the description and the avatar.
function ProfilePage() {
  const { username } = useParams();
  const loggedUser = useAppSelector((state) => state.auth.user);

  const [profile, setProfile] = useState<Profile | null>(null);
  const [status, setStatus] = useState<ProfilePageStatus>('loading');

  const [isEditing, setIsEditing] = useState(false);
  const [description, setDescription] = useState('');
  const [avatarUrl, setAvatarUrl] = useState('');
  const [saveFailed, setSaveFailed] = useState(false);

  useEffect(() => {
    // Ignore responses that belong to a previous username (or to an unmounted page)
    let cancelled = false;

    async function loadProfile() {
      setProfile(null);
      setStatus('loading');
      setIsEditing(false);

      if (!username) {
        setStatus('notFound');
        return;
      }

      try {
        const response = await axios.get<Profile>(getEnv().API_BASE_URL + '/users/' + username);
        if (!cancelled) {
          setProfile(response.data);
          setStatus('success');
        }
      } catch (error) {
        if (!cancelled) {
          if (axios.isAxiosError(error) && error.response?.status === 404) {
            setStatus('notFound');
          } else {
            setStatus('error');
          }
        }
      }
    }

    void loadProfile();
    return () => {
      cancelled = true;
    };
  }, [username]);

  const isMyProfile = loggedUser !== null && profile !== null && loggedUser.username === profile.username;

  function handleEditClick() {
    if (profile === null) {
      return;
    }
    // The profile has null in the empty fields, but the inputs need a text
    setDescription(profile.description ?? '');
    setAvatarUrl(profile.avatarUrl ?? '');
    setSaveFailed(false);
    setIsEditing(true);
  }

  function handleCancelClick() {
    setIsEditing(false);
  }

  async function handleSave(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    const changes: ProfileChanges = { description, avatarUrl };
    try {
      const response = await axios.put<Profile>(getEnv().API_BASE_URL + '/users/' + username, changes, {
        withCredentials: true,
      });
      setProfile(response.data);
      setIsEditing(false);
    } catch {
      setSaveFailed(true);
    }
  }

  let content: ReactNode;
  if (status === 'loading') {
    content = <p>Loading profile...</p>;
  } else if (status === 'notFound') {
    content = <p>User not found.</p>;
  } else if (status === 'error') {
    content = <p>Could not load the profile.</p>;
  } else if (profile !== null) {
    content = (
      <>
        <ProfileCard profile={profile} />
        {isMyProfile && !isEditing && (
          <button type="button" className="btn btn-primary mt-3" onClick={handleEditClick}>
            Edit profile
          </button>
        )}
        {isMyProfile && isEditing && (
          <form onSubmit={handleSave} className="mt-3">
            <FormField label="Description" type="textarea" value={description} onChange={setDescription} />
            <FormField label="Avatar URL" type="text" value={avatarUrl} onChange={setAvatarUrl} />
            {saveFailed && <p className="text-danger">Could not save the profile.</p>}
            <button type="submit" className="btn btn-primary me-2">
              Save
            </button>
            <button type="button" className="btn btn-secondary" onClick={handleCancelClick}>
              Cancel
            </button>
          </form>
        )}
      </>
    );
  } else {
    content = <p>Loading profile...</p>;
  }

  return <main className="container py-4">{content}</main>;
}

export default ProfilePage;
