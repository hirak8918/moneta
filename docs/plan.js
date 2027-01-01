// Match Plan.amount in the Android app, with 1 January at index zero.
function amount(day) {
  if (day === 364) return 183;
  const pair = Math.floor(day / 2);
  const low = pair < 156 ? 1 + (pair % 3) * 52 + Math.floor(pair / 3) : pair + 1;
  return day % 2 === 0 ? low : 366 - low;
}

const months = Array.from({ length: 12 }, (_, index) => ({
  name: new Date(2027, index, 1).toLocaleString("en-IN", { month: "long" }),
  classic: 0,
  moneta: 0
}));

for (let day = 0; day < 365; day++) {
  const month = months[new Date(2027, 0, day + 1).getMonth()];
  month.classic += day + 1;
  month.moneta += amount(day);
}

const chart = document.getElementById("chart-bars");
const maximum = Math.max(...months.flatMap(month => [month.classic, month.moneta]));
const rupees = value => "₹" + value.toLocaleString("en-IN");
const height = value => (100 * value / maximum) + "%";

function selectMonth(index) {
  const selected = chart.children[index];
  if (selected.getAttribute("aria-pressed") === "true") return;

  const month = months[index];
  for (const button of chart.children) {
    button.setAttribute("aria-pressed", String(button === selected));
  }
  document.getElementById("month-name").textContent = month.name;
  document.getElementById("classic-amount").textContent = rupees(month.classic);
  document.getElementById("moneta-amount").textContent = rupees(month.moneta);
}

months.forEach(({ name, classic, moneta }, index) => {
  const button = document.createElement("button");
  button.type = "button";
  button.className = "month";
  button.setAttribute("aria-label", `${name}, classic ${rupees(classic)}, Moneta ${rupees(moneta)}`);
  button.innerHTML = `
    <span class="bars">
      <span class="bar classic" style="--height:${height(classic)}"></span>
      <span class="bar moneta" style="--height:${height(moneta)}"></span>
    </span>
    <span class="month-label">
      <span class="month-name">${name.slice(0, 3)}</span>
      <span class="month-initial">${name[0]}</span>
    </span>`;
  button.addEventListener("click", () => selectMonth(index));
  button.addEventListener("focus", () => selectMonth(index));
  button.addEventListener("pointerenter", event => {
    if (event.pointerType === "mouse") selectMonth(index);
  });
  button.addEventListener("keydown", event => {
    const targets = { ArrowLeft: index - 1, ArrowRight: index + 1, Home: 0, End: 11 };
    if (!(event.key in targets)) return;
    event.preventDefault();
    chart.children[targets[event.key]]?.focus();
  });
  chart.append(button);
});

selectMonth(11);
chart.hidden = false;
