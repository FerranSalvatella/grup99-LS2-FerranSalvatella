import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../store/hooks';
import { logOut } from '../store/authSlice';
import SearchBar from './SearchBar';

function NavBar() {
  const dispatch = useAppDispatch();
  const user = useAppSelector((state) => state.auth.user);
  const [isScrolled, setIsScrolled] = useState(false);

  // When the page is scrolled down, the menu bar becomes more compact (see .app-navbar.is-scrolled)
  useEffect(() => {
    function handleWindowScroll() {
      setIsScrolled(window.scrollY > 10);
    }

    window.addEventListener('scroll', handleWindowScroll);
    return () => {
      window.removeEventListener('scroll', handleWindowScroll);
    };
  }, []);

  function handleLogOutClick() {
    dispatch(logOut());
  }

  return (
    <nav aria-label="Main navigation" className={isScrolled ? 'app-navbar is-scrolled' : 'app-navbar'}>
      <div className="app-navbar-content">
        <span className="app-navbar-brand">
          {/* The logo is decoration: the name "ProTube" next to it already says what it is */}
          <img src="/protube-imago-removebg-preview.png" alt="" className="app-navbar-logo" />
          ProTube
        </span>
        <Link to="/" className="app-navbar-link">
          Home
        </Link>
        <SearchBar />
        <div className="app-navbar-links">
          {user === null && (
            <Link to="/login" className="app-navbar-link">
              Log in
            </Link>
          )}
          {user === null && (
            <Link to="/register" className="app-navbar-link">
              Register
            </Link>
          )}
          {user !== null && (
            <Link to="/upload" className="app-navbar-link">
              Upload
            </Link>
          )}
          {user !== null && (
            <Link to="/analytics" className="app-navbar-link">
              Analytics
            </Link>
          )}
          {user !== null && (
            <Link to={'/users/' + user.username} className="app-navbar-link">
              {user.username}
            </Link>
          )}
          {user !== null && (
            <button type="button" className="app-navbar-button" onClick={handleLogOutClick}>
              Log out
            </button>
          )}
        </div>
      </div>
    </nav>
  );
}

export default NavBar;
