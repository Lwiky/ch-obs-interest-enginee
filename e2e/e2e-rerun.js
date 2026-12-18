async page => {
  const shotDir = process.env.E2E_SHOT_DIR || "docs/verification/e2e-screenshots";
  const api = process.env.E2E_API_BASE || "http://localhost:8082/api";
  const results = {};
  const notes = [];
  const runId = Date.now();

  const seedSchemes = [
    { schemeId: "SCH-HKD-STD-01", versionNo: 1, schemeName: "HKD Standard Tier", calcMode: "SIMPLE", tierMethod: "STRAIGHT", dayOption: "C", baseRateCode: "BRHKD0", marginPct: 0, marginAdditive: 0, minRate: 0, maxRate: 1 },
    { schemeId: "SCH-HKD-MULTI-01", versionNo: 1, schemeName: "HKD Multi-Step Simple", calcMode: "SIMPLE", tierMethod: "MULTI_STEP", dayOption: "C", baseRateCode: "BRHKD0", marginPct: 0, marginAdditive: 0, minRate: 0, maxRate: 1 },
    { schemeId: "SCH-HKD-COMPOUND-01", versionNo: 1, schemeName: "HKD Multi-Step Compound", calcMode: "COMPOUND", tierMethod: "MULTI_STEP", dayOption: "C", baseRateCode: "BRHKD0", marginPct: 0, marginAdditive: 0, minRate: 0, maxRate: 1 },
    { schemeId: "SCH-CNY-ESSA-01", versionNo: 1, schemeName: "CNY ESSA 2D Matrix", calcMode: "SIMPLE", tierMethod: "STRAIGHT", dayOption: "C", baseRateCode: "CNYTDR", marginPct: 0.0025, marginAdditive: 0, minRate: 0, maxRate: 1 },
    { schemeId: "SCH-HKD-STAFF-01", versionNo: 1, schemeName: "HKD Staff Salary", calcMode: "SIMPLE", tierMethod: "STRAIGHT", dayOption: "C", baseRateCode: "BRHKD0", marginPct: 0, marginAdditive: 0, minRate: 0, maxRate: 1 },
    { schemeId: "SCH-AUD-MSA-01", versionNo: 1, schemeName: "AUD MSA Tiers", calcMode: "SIMPLE", tierMethod: "STRAIGHT", dayOption: "C", baseRateCode: "ONAUBD", marginPct: 0, marginAdditive: 0, minRate: 0, maxRate: 1 },
    { schemeId: "SCH-USD-EMSA-01", versionNo: 1, schemeName: "USD EMSA Layered", calcMode: "SIMPLE", tierMethod: "STRAIGHT", dayOption: "C", baseRateCode: "USDTD2", marginPct: -0.1, marginAdditive: 0, minRate: 0.00001, maxRate: 0.001 },
    { schemeId: "SCH-USD-CORP-01", versionNo: 1, schemeName: "USD Corporate Tiers", calcMode: "SIMPLE", tierMethod: "STRAIGHT", dayOption: "C", baseRateCode: "USDEMD", marginPct: 0, marginAdditive: 0, minRate: 0, maxRate: 1 },
    { schemeId: "SCH-CIRCCCL07", versionNo: 1, schemeName: "HKD Promotional 6%", calcMode: "SIMPLE", tierMethod: "STRAIGHT", dayOption: "C", baseRateCode: "BRHKD0", marginPct: 0, marginAdditive: 0, minRate: 0, maxRate: 1 },
    { schemeId: "CIRCCCL00", versionNo: 1, schemeName: "HKD Default 4%", calcMode: "SIMPLE", tierMethod: "STRAIGHT", dayOption: "C", baseRateCode: "BRHKD0", marginPct: 0, marginAdditive: 0, minRate: 0, maxRate: 1 },
    { schemeId: "SCH-HKD-CAP-01", versionNo: 1, schemeName: "HKD Capped 6%", calcMode: "SIMPLE", tierMethod: "STRAIGHT", dayOption: "C", baseRateCode: "BRHKD0", marginPct: 0, marginAdditive: 0, minRate: 0, maxRate: 0.06 }
  ];
  const fixingSeeds = [
    { code: "BRHKD0", rate: 0.00001, fallback: null },
    { code: "HIBOR", rate: 0.005, fallback: null },
    { code: "CNYTDR", rate: 0.0025, fallback: null },
    { code: "ONAUBD", rate: 0.02575, fallback: null },
    { code: "AUDTD2", rate: 0.025034, fallback: null },
    { code: "USDTD2", rate: 0.000819, fallback: "USDTDR" },
    { code: "USDTDR", rate: 0.00001, fallback: null },
    { code: "USDEMD", rate: 0.0007371, fallback: null }
  ];

  const nav = async (label) => {
    await page.getByRole("button", { name: label, exact: true }).click();
    await page.waitForTimeout(350);
  };
  const cleanMoney = (s) => String(s || "").replace(/^[A-Z]{3}\s+/, "").replace(/,/g, "").trim();
  const deriveDisplay = (s) => Number.isFinite(Number(String(s).replace(/,/g, ""))) ? Math.abs(Number(String(s).replace(/,/g, ""))).toFixed(2) : "";
  const overlay = async (lines) => page.evaluate((ls) => {
    document.getElementById("e2e-overlay")?.remove();
    const d = document.createElement("div");
    d.id = "e2e-overlay";
    d.style.cssText = "position:fixed;right:18px;bottom:18px;z-index:99999;max-width:470px;padding:12px 14px;background:rgba(255,255,255,.97);border:2px solid #DB0011;border-radius:8px;box-shadow:0 8px 28px rgba(0,0,0,.22);font:12px/1.45 Arial,sans-serif;color:#1A1A1A;pointer-events:none";
    ls.forEach((x, i) => {
      const line = document.createElement("div");
      line.textContent = String(x);
      if (i === 0) line.style.cssText = "font-weight:700;color:#DB0011;margin-bottom:4px";
      d.appendChild(line);
    });
    document.body.appendChild(d);
  }, lines);
  const clearOverlay = async () => page.evaluate(() => document.getElementById("e2e-overlay")?.remove());

  const restoreSeed = async () => page.evaluate(async (args) => {
    let failed = 0;
    for (const s of args.schemes) {
      const body = Object.assign({}, s, { effectiveFrom: "2000-01-01", effectiveTo: "2099-12-31" });
      const r = await fetch(args.api + "/schemes", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(body) });
      if (r.status >= 300) failed++;
    }
    for (const f of args.fixings) {
      for (let year = 2000; year <= 2030; year++) {
        const date = year + "-01-03";
        const r = await fetch(args.api + "/fixings/" + f.code + "/" + date, {
          method: "PUT", headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ appliedRate: f.rate, status: "ACTIVE", fallbackRateCode: f.fallback })
        });
        if (r.status >= 300) failed++;
      }
    }
    const extra = await fetch(args.api + "/fixings/USDTDR/1999-12-31", {
      method: "PUT", headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ appliedRate: 0.00001, status: "ACTIVE", fallbackRateCode: null })
    });
    if (extra.status >= 300) failed++;
    const acct = await fetch(args.api + "/accounts/ACC-CNY-E2E", {
      method: "PUT", headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        accountId: "ACC-CNY-E2E", currency: "CNY", productCode: "AVA", customerGroup: "3",
        staffInd: "N", nciExemptInd: "N", schemeOverrideId: "SCH-CNY-ESSA-01",
        overrideFromDate: null, overrideToDate: null,
        dayEndLedgerBalance: 50000, totalRelationshipBalance: 1250000, openingAccruedInterest: 0
      })
    });
    if (acct.status >= 300) failed++;
    return failed;
  }, { api, schemes: seedSchemes, fixings: fixingSeeds });

  const setDayOption = async (schemeId, dayOption) => page.evaluate(async (args) => {
    const schemes = await (await fetch(args.api + "/schemes")).json();
    const s = schemes.find((x) => x.schemeId === args.schemeId);
    const seed = args.schemes.find((x) => x.schemeId === args.schemeId);
    const body = Object.assign({}, seed, { dayOption: args.dayOption, effectiveFrom: "2000-01-01", effectiveTo: "2099-12-31" });
    const resp = await fetch(args.api + "/schemes", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(body) });
    return { status: resp.status, text: await resp.text() };
  }, { api, schemeId, dayOption, schemes: seedSchemes });

  const cases = [
    { id: "TC-006", account: "ACC-CNY-E2E", ccy: "CNY", opening: "0", from: "2026-12-04", to: "2026-12-05", bal: "50000", trb: "1250000", expected: "0.36111", scheme: "SCH-CNY-ESSA-01", dayOption: "B", note: "Dedicated CNY fixture account resolves SCH-CNY-ESSA-01; Excel Method B / 360 applied." },
    { id: "TC-007", account: "ACC-STAFF-01", ccy: "HKD", opening: "0", from: "2026-12-04", to: "2026-12-05", bal: "500000", trb: "500000", expected: "13.71233", staff: true, note: "Staff preferential spread checkbox active; BRHKD0 seed restored." },
    { id: "TC-008", account: "ACC-AUD-01", ccy: "AUD", opening: "0", from: "2026-12-04", to: "2026-12-05", bal: "1000000", trb: "1000000", expected: "0.09444", scheme: "SCH-AUD-MSA-01", dayOption: "B", note: "Excel Method B / 360; AUDTD2 and ONAUBD seeds restored." },
    { id: "TC-009", account: "ACC-USD-01", ccy: "USD", opening: "0", from: "2026-12-04", to: "2026-12-05", bal: "100000", trb: "100000", expected: "0.00278", scheme: "SCH-USD-EMSA-01", dayOption: "B", note: "Excel Method B / 360; scheme floor 0.001% restored." },
    { id: "TC-010", account: "ACC-USD-02", ccy: "USD", opening: "0", from: "2026-12-04", to: "2026-12-05", bal: "35000000", trb: "35000000", expected: "0.97222", scheme: "SCH-USD-CORP-01", dayOption: "B", note: "Excel Method B / 360; USDEMD seed restored." },
    { id: "TC-025", account: "ACC-USD-01", ccy: "USD", opening: "0", from: "1999-12-31", to: "2000-01-01", bal: "100000", trb: "100000", expected: "0.00278", scheme: "SCH-USD-EMSA-01", dayOption: "B", note: "USDTD2 absent at 1999-12-31; prior-day USDTDR fallback fixture used." }
  ];

  try {
    for (const c of cases) {
      try {
        if (c.scheme) {
          const r = await setDayOption(c.scheme, c.dayOption);
          if (r.status >= 300) throw new Error(r.status + " " + r.text);
        }
        await nav("Golden Test Runner");
        await nav("Interest Simulator");
        await page.waitForSelector("[role=combobox]");
        await page.locator("[role=combobox]").click();
        await page.locator("[role=option]").filter({ hasText: c.account }).click();
        const fill = async (label, value) => page.getByLabel(label, { exact: true }).fill(String(value));
        await fill("Currency", c.ccy);
        await fill("Opening accrued", c.opening);
        await fill("Processing date", c.from);
        await fill("Next processing date", c.to);
        await fill("Day-end ledger balance", c.bal);
        await fill("Total relationship balance", c.trb);
        const staff = page.getByLabel(/Staff salary preferential plan/);
        if (await staff.isChecked() !== !!c.staff) await staff.setChecked(!!c.staff);
        const exemption = page.getByLabel(/NCI exemption flag active/);
        if (await exemption.isChecked() !== false) await exemption.setChecked(false);
        await page.getByRole("button", { name: "Calculate interest" }).click();
        await page.waitForTimeout(700);
        const err = page.locator("[role=alert]");
        let observed;
        if (await err.count() && await err.isVisible()) {
          observed = { stored: "0.00000", display: "0.00", classification: "ERROR", errorText: await err.innerText() };
        } else {
          observed = await page.evaluate(() => {
            const card = (prefix) => {
              const p = Array.from(document.querySelectorAll("p.label")).find((x) => x.textContent.trim().startsWith(prefix));
              return p?.nextElementSibling?.textContent?.trim() || "";
            };
            const label = Array.from(document.querySelectorAll("span.label")).find((x) => x.textContent.trim() === "Resolved scheme");
            const spans = label ? Array.from(label.parentElement.querySelectorAll("span")) : [];
            const row = Array.from(document.querySelectorAll("div")).find((x) => x.textContent.trim().startsWith("Resolved scheme"));
            return {
              stored: card("Stored accrual"), display: card("Display / payout"), factor: card("Daily rate factor"),
              raw: card("Raw calculated amount"), classification: spans[2]?.textContent.trim() || "",
              scheme: spans[1]?.textContent.trim() || ""
            };
          });
          observed.stored = cleanMoney(observed.stored);
          observed.display = cleanMoney(observed.display);
        }
        await overlay([
          c.id + " · Browser UI · Interest Simulator (configuration re-verified)",
          c.account + " · " + c.ccy + " · " + c.from + " → " + c.to + " · bal " + c.bal + " · TRB " + c.trb,
          "Excel expected stored: " + c.expected,
          "UI stored: " + observed.stored + " | Display: " + observed.display + " | Type: " + observed.classification,
          "Resolved scheme: " + (observed.scheme || "—"),
          c.note
        ]);
        await page.screenshot({ path: shotDir + "/" + c.id + ".png", fullPage: true });
        results[c.id] = {
          id: c.id, method: "Browser UI - Interest Simulator", account: c.account,
          inputs: c.ccy + " · " + c.from + "→" + c.to + " · bal " + c.bal + " · TRB " + c.trb + " · opening " + c.opening + (c.staff ? " · STAFF" : ""),
          expected: c.expected, actualStored: observed.stored, actualDisplay: observed.display,
          actualClassification: observed.classification, screenshot: c.id + ".png",
          note: c.note + (observed.errorText ? " Engine response: " + observed.errorText : ""),
          factor: observed.factor || "", raw: observed.raw || "", rerun: true
        };
        await clearOverlay();
      } catch (e) {
        notes.push(c.id + " rerun error: " + String(e && e.message || e));
      }
    }
  } catch (e) {
    notes.push("rerun loop error: " + String(e && e.message || e));
  }

  return "@@E2E_JSON@@" + JSON.stringify({ results, notes, runId, generatedAt: new Date().toISOString() });
}
