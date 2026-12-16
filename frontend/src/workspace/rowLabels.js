// Keep the compact layout in sync with translated table headings after each render.
export function rowLabels(table) {
  const headings = Array.from(table.tHead.rows[0].cells, (cell) => cell.textContent.trim())
  for (const row of table.tBodies[0].rows) {
    for (const cell of row.cells) {
      const label = headings[cell.cellIndex]
      if (cell.dataset.label !== label) cell.dataset.label = label
    }
  }
}
