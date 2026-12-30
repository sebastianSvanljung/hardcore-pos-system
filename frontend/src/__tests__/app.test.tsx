import { expect, jest, test } from "@jest/globals";
import "@testing-library/jest-dom/jest-globals";
import { fireEvent, render, screen } from "@testing-library/react";

import App from "../App";

function serverAnswers(response: Partial<Response>) {
  globalThis.fetch = jest
    .fn<typeof fetch>()
    .mockResolvedValue(response as Response);
}

test("show each menu item with its price", async () => {
  serverAnswers({
    ok: true,
    json: async () => [{ id: 1, name: "Latte", priceMinor: 380 }],
  });

  render(<App />);

  expect(await screen.findByRole("listitem")).toHaveTextContent(
    "Latte - $3.80",
  );
});

test("says so when the menu cannot be loaded", async () => {
  serverAnswers({ ok: false, status: 500 });

  render(<App />);

  expect(await screen.findByRole("alert")).toHaveTextContent(
    "Failed to load menu items",
  );
});

test("adds tapped items to the basket and totals them", async () => {
  serverAnswers({
    ok: true,
    json: async () => [{ id: 1, name: "Latte", priceMinor: 380 }],
  });

  render(<App />);

  const latteButton = await screen.findByRole("button", { name: /Latte/ });
  fireEvent.click(latteButton);
  fireEvent.click(latteButton);

  expect(screen.getByText("2 x Latte")).toBeInTheDocument();
  expect(screen.getByText("Total: $7.60")).toBeInTheDocument();
});

test("removes one of an item and drops the line at zero", async () => {
  serverAnswers({
    ok: true,
    json: async () => [{ id: 1, name: "Latte", priceMinor: 380 }],
  });

  render(<App />);

  const latteButton = await screen.findByRole("button", { name: /Latte/ });
  fireEvent.click(latteButton);
  fireEvent.click(latteButton);

  const removeButton = screen.getByRole("button", { name: "Remove one Latte" });
  fireEvent.click(removeButton);
  expect(screen.getByText("1 x Latte")).toBeInTheDocument();
  expect(screen.getByText("Total: $3.80")).toBeInTheDocument();

  fireEvent.click(removeButton);
  expect(screen.queryByText("1 x Latte")).not.toBeInTheDocument();
  expect(screen.getByText("Total: $0.00")).toBeInTheDocument();
});