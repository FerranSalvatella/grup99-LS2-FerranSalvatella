import { FormEvent, useState } from 'react';
import { createSearchParams, useNavigate } from 'react-router-dom';

// Search form for the menu. Enter (or the button) opens /search?q=text, an empty search opens the home page.
function SearchBar() {
  const navigate = useNavigate();
  const [text, setText] = useState('');

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    const cleanText = text.trim();
    if (cleanText === '') {
      navigate('/');
      return;
    }

    // createSearchParams writes the text in a safe way for the url (spaces become "+")
    const searchParams = createSearchParams({ q: cleanText });
    navigate({ pathname: '/search', search: searchParams.toString() });
  }

  return (
    <form onSubmit={handleSubmit} className="app-search">
      <input
        type="search"
        aria-label="Search videos"
        placeholder="Search"
        className="app-search-input"
        value={text}
        onChange={(event) => setText(event.target.value)}
      />
      <button type="submit" className="app-search-button">
        Search
      </button>
    </form>
  );
}

export default SearchBar;
