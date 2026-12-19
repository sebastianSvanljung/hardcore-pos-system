import { expect, jest, test } from "@jest/globals";
import "@testing-library/jest-dom/jest-globals";
import { render, screen } from "@testing-library/react";

import App from "../App";


function serverAnswers(response: Partial<Response>) {
    globalThis.fetch = jest.fn<typeof fetch>().mockResolvedValue(response as Response)
}

test("show each menu item with its price", async() => {
    serverAnswers({
        ok: true,
        json: async () => [{ id: 1, name: 'Latte', priceMinor: 380 }],

    })


    render (<App />)


    expect(await screen.findByRole('listitem')).toHaveTextContent('Latte - $3.80')
})

test('says so when the menu cannot be loaded', async() => {
    serverAnswers({ ok: false, status: 500 })

    render(<App />)

    expect(await screen.findByRole('alert')).toHaveTextContent('Failed to load menu items')
})