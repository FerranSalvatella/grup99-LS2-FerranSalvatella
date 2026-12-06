import { Link } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../store/hooks';
import { logOut } from '../store/authSlice';
import SearchBar from './SearchBar';

function NavBar() {
  const dispatch = useAppDispatch();
  const user = useAppSelector((state) => state.auth.user);

  function handleLogOutClick() {
    dispatch(logOut());
  }

  return (
    <nav aria-label="Main navigation">
      <span>ProTube</span>
      <Link to="/">Home</Link>
      <SearchBar />
      {user === null && <Link to="/login">Log in</Link>}
      {user === null && <Link to="/register">Register</Link>}
      {user !== null && <Link to="/upload">Upload</Link>}
      {user !== null && <Link to="/analytics">Analytics</Link>}
      {user !== null && <Link to={'/users/' + user.username}>{user.username}</Link>}
      {user !== null && <button onClick={handleLogOutClick}>Log out</button>}
    </nav>
  );
}

export default NavBar;
