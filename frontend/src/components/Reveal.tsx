import { useEffect, useRef, useState } from 'react';
import type { ReactNode } from 'react';

interface RevealProps {
  children: ReactNode;
  // Position in a list: each item waits a little more, so the list appears one item after another
  order?: number;
}

const DELAY_BETWEEN_ITEMS_IN_SECONDS = 0.06;
const MAXIMUM_DELAY_IN_SECONDS = 0.4;

// Shows its content with a soft "rise and fade in" effect when it enters the screen (like the Apple website).
// The effect itself is in apple-theme.css (.reveal and .reveal.is-visible).
function Reveal({ children, order = 0 }: RevealProps) {
  const elementRef = useRef<HTMLDivElement>(null);
  const [isVisible, setIsVisible] = useState(false);

  useEffect(() => {
    const element = elementRef.current;

    // Old browsers (and the Jest test environment) have no IntersectionObserver: show the content at once
    if (element === null || typeof IntersectionObserver === 'undefined') {
      setIsVisible(true);
      return;
    }

    // IntersectionObserver tells us when the element enters the screen
    const observer = new IntersectionObserver((entries) => {
      for (const entry of entries) {
        if (entry.isIntersecting) {
          setIsVisible(true);
          observer.disconnect();
        }
      }
    });
    observer.observe(element);

    return () => {
      observer.disconnect();
    };
  }, []);

  let delayInSeconds = order * DELAY_BETWEEN_ITEMS_IN_SECONDS;
  if (delayInSeconds > MAXIMUM_DELAY_IN_SECONDS) {
    delayInSeconds = MAXIMUM_DELAY_IN_SECONDS;
  }

  return (
    <div
      ref={elementRef}
      className={isVisible ? 'reveal is-visible' : 'reveal'}
      style={{ transitionDelay: delayInSeconds + 's' }}
    >
      {children}
    </div>
  );
}

export default Reveal;
