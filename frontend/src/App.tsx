import { useEffect, useState } from "react";

type MenuItem = {
  id: number;
  name: string;
  priceMinor: number;
};

type BasketLine = {
  menuItem: MenuItem;
  quantity: number;
};

function formatPrice(priceMinor: number) {
  return `$${(priceMinor / 100).toFixed(2)}`;
}

function App() {
  const [menuItems, setMenuItems] = useState<MenuItem[]>([]);
  const [errorMessage, setErrorMessage] = useState("");
  const [basket, setBasket] = useState<BasketLine[]>([]);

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

  function addToBasket(menuItem: MenuItem) {
    setBasket((currentBasket) => {
      const alreadyThere = currentBasket.some(
        (line) => line.menuItem.id === menuItem.id,
      );
      if (!alreadyThere) {
        return [...currentBasket, { menuItem, quantity: 1 }];
      }
      return currentBasket.map((line) =>
        line.menuItem.id === menuItem.id
          ? { ...line, quantity: line.quantity + 1 }
          : line,
      );
    });
  }

function removeFromBasket(menuItemId: number) {
    setBasket((currentBasket) => {
      const withOneRemoved = currentBasket.map((line) =>
        line.menuItem.id === menuItemId
          ? { ...line, quantity: line.quantity - 1 }
          : line,
        );
          return withOneRemoved.filter((line) => line.quantity > 0);
    });
}



  const totalMinor = basket.reduce(
    (sum, line) => sum + line.menuItem.priceMinor * line.quantity,
    0,
  );

  return (
    <main>
      <h1>Menu</h1>
      {errorMessage && <p role="alert">{errorMessage}</p>}
      <ul>
        {menuItems.map((menuItem) => (
          <li key={menuItem.id}>
            <button type="button" onClick={() => addToBasket(menuItem)}>
              {menuItem.name} - {formatPrice(menuItem.priceMinor)}
            </button>
          </li>
        ))}
      </ul>

      <h2>Basket</h2>
      <ul>
        {basket.map((line) => (
          <li key={line.menuItem.id}>
            {line.quantity} x {line.menuItem.name}
            <button
              type="button"
              aria-label={`Remove one ${line.menuItem.name}`}
              onClick={() => removeFromBasket(line.menuItem.id)}>
            </button>
          </li>
        ))}
      </ul>
      <p>Total: {formatPrice(totalMinor)}</p>
    </main>
  );
}

export default App;
