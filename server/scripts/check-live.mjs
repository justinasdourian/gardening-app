// Checks a freshly deployed copy. `test` also asks for one real suggestion, which proves the key, Claude and the
// database (a fraction of a cent). `production` checks that the usage page refuses a visitor without a pass.
const target = process.argv[2];
const api = target === "production" ? "https://api.heirloomgarden.app" : "https://api-dev.heirloomgarden.app";

/** A new address can take a few minutes to get its certificate, so this keeps trying. */
async function expectStatus(label, url, wanted, options = {}) {
  let got = "";
  for (let attempt = 1; attempt <= 20; attempt++) {
    try {
      const response = await fetch(url, { redirect: "manual", ...options });
      got = `${response.status} ${(await response.text()).slice(0, 200)}`;
      if (wanted.includes(response.status)) return console.log(`::notice title=${label}::${got.replace(/\s+/g, " ")}`);
    } catch (failure) {
      got = failure.cause?.code ?? failure.message;
    }
    await new Promise((resolve) => setTimeout(resolve, 15_000));
  }
  console.log(`::error title=${label}::wanted ${wanted.join(" or ")}, got ${got.replace(/\s+/g, " ")}`);
  process.exitCode = 1;
}

await expectStatus("Bad request is refused", `${api}/v1/timing`, [400], { method: "POST", body: "{}" });

if (target === "production") {
  // Access answers with a sign-in redirect. The Worker answers 403 if Access isn't in front of it.
  await expectStatus("Usage page is closed", "https://usage.heirloomgarden.app/", [302, 403]);
} else {
  await expectStatus("A real suggestion", `${api}/v1/timing`, [200], {
    method: "POST",
    body: JSON.stringify({
      crop: "tomato",
      variety: "",
      sowing: "planted",
      zone: 7,
      phoneId: "00000000-0000-4000-8000-000000000000",
    }),
  });
}
