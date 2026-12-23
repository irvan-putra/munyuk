// Browser preview of the munyuk renderer: same pet package, same grid rules as the app.
const FRAME_WIDTH = 192;
const FRAME_HEIGHT = 208;
const COLUMNS = 8;

const LOOPS = {
  idle: { row: 0, frames: 6, frameMillis: 180 },
  walk: { row: 1, frames: 4, frameMillis: 180 },
};

const canvas = document.getElementById("pet");
const context = canvas.getContext("2d");
const status = document.getElementById("status");
const buttons = { idle: document.getElementById("idle"), walk: document.getElementById("walk") };

let atlas = null;
let loop = LOOPS.idle;
let startedAt = 0;

function cellAt(now) {
  const elapsed = Math.max(0, now - startedAt);
  const index = Math.floor(elapsed / loop.frameMillis) % loop.frames;
  return { row: loop.row, column: index };
}

function draw(now) {
  if (atlas) {
    const { row, column } = cellAt(now);
    context.clearRect(0, 0, canvas.width, canvas.height);
    context.drawImage(
      atlas,
      column * FRAME_WIDTH, row * FRAME_HEIGHT, FRAME_WIDTH, FRAME_HEIGHT,
      0, 0, canvas.width, canvas.height,
    );
  }
  requestAnimationFrame(draw);
}

function play(name) {
  loop = LOOPS[name];
  startedAt = performance.now();
  for (const [key, button] of Object.entries(buttons)) {
    button.setAttribute("aria-pressed", String(key === name));
  }
}

async function load() {
  const manifest = await fetch("pets/munyuk/pet.json").then((response) => {
    if (!response.ok) throw new Error(`pet.json answered ${response.status}`);
    return response.json();
  });
  if (manifest.spritesheetPath !== "spritesheet.png") {
    throw new Error(`unexpected spritesheetPath ${manifest.spritesheetPath}`);
  }
  atlas = new Image();
  await new Promise((resolve, reject) => {
    atlas.onload = resolve;
    atlas.onerror = () => reject(new Error("the atlas did not load"));
    atlas.src = `pets/munyuk/${manifest.spritesheetPath}`;
  });
  if (atlas.naturalWidth !== FRAME_WIDTH * COLUMNS || atlas.naturalHeight % FRAME_HEIGHT !== 0) {
    throw new Error(`the atlas is ${atlas.naturalWidth}x${atlas.naturalHeight}, not whole 192x208 frames`);
  }
  status.textContent = `${manifest.displayName} · ${atlas.naturalHeight / FRAME_HEIGHT} rows · ${manifest.description}`;
  play("idle");
}

buttons.idle.addEventListener("click", () => play("idle"));
buttons.walk.addEventListener("click", () => play("walk"));

requestAnimationFrame(draw);
load().catch((error) => {
  status.textContent = error.message;
});
