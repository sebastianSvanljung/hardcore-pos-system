import { useEffect, useState } from "react";

type MenuItem = {
  id: number;
  name: string;
  priceMinor: number;
};

function App() {
  const [menuItems, setMenuItems] = useState<MenuItem[]>([]);
  const [errorMessage, setErrorMessage] = useState("");

  useEffect(() => {
    async function loadMenu() {
      try {
        const response = await fetch("/api/menu-items");
        if (!response.ok) {
          throw new Error(`Server answered with status ${response.status}`);
        }
        const items = (await response.json()) as MenuItem[];
        setMenuItems(items);
      } catch {
        setErrorMessage("Failed to load menu items, Is the server running?");
      }
    }

    loadMenu();
  }, []);
  return (
    <main>
      <h1>Menu</h1>
      {errorMessage && <p role="alert">{errorMessage}</p>}
      <ul>
        {menuItems.map((menuItem) => (
          <li key={menuItem.id}>
            {menuItem.name} - ${(menuItem.priceMinor / 100).toFixed(2)}
          </li>
        ))}
      </ul>
    </main>
  );
}


export default App
