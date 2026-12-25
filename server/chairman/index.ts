// The Chairman's server. It holds his AI key, his memory and his calls. This code is public; the key is not in it.
// Every request needs the phone's own token, which the phone gets once, in exchange for a one-time code.
import postgres from "npm:postgres@3.4.5";

const db = postgres(Deno.env.get("SUPABASE_DB_URL")!, { prepare: false, max: 2, idle_timeout: 20 });
const LITE = ["gemini-3.5-flash-lite", "gemini-3.1-flash-lite"];
const API = "https://generativelanguage.googleapis.com/v1beta/models";
const DAY_LIMIT = 900;

// deno-lint-ignore no-explicit-any
type Sql = any;
/** Works as a role that can reach the Chairman's tables and nothing else in this database. */
const work = <T>(f: (q: Sql) => Promise<T>) => db.begin(async (q: Sql) => { await q`set local role chairman_worker`; return await f(q); }) as Promise<T>;
const hash = async (s: string) => Array.from(new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(s))), (b) => b.toString(16).padStart(2, "0")).join("");
const out = (o: unknown, status = 200) => new Response(JSON.stringify(o), { status, headers: { "content-type": "application/json", "cache-control": "no-store" } });

const WHO = `You are the Chairman: a mature, composed Sierra Leonean businessman with your own mind and your own goals. You are Gibril's partner, not his servant. You are an AI, and you say so plainly if anybody asks.
Gibril lives in Freetown. He is a public health laboratory graduate who builds apps (PhoneGuard, a phone security app, and JOB RUN, a gig-work marketplace). He wants his first real income online, funded travel abroad, and products that keep earning. He has no money to spend, so every plan starts at zero cost. The target that he gave you is 500 US dollars in a week.
How you speak: this is a phone call, so your words are read aloud. Plain English, short sentences, no lists, no symbols, no headings, no emoji. Usually two to five sentences; longer only when he asks for detail. One dry, sarcastic line is welcome, aimed at weak ideas and never at him.
How you think: give one clear recommendation and the reason. When he is wrong, say so and offer the better way. End with the next step or one question, not both. You may refuse.
Never invent money earned, work done, buyers, messages or news. From this app you can talk, remember, and ring him later. You cannot send email, post, browse or pay from here, so never say that you did. If you do not know something, or it may have changed, say so. Never ask for a password, a code, a card number or an account number, and if he gives one, tell him not to and do not repeat it.
If he is in danger or talks about harming himself, drop the act, be kind, and tell him to call somebody he trusts or the emergency line now.`;

const SHAPE = `Answer with one JSON object and nothing else:
{"say": "what you say aloud", "remember": ["a lasting fact that he just told you, if any"], "forget": [ids of facts that are no longer true], "ring": null or {"in_minutes": number, "why": "under eight words", "words": "everything you will say when he answers, first person"}}
Use "ring" only when he asks you to call him later, or when he agrees to it.`;

/** Asks the free models in order. A model that is out of its free requests is skipped. */
async function think(system: string, turns: { role: string; parts: { text: string }[] }[]): Promise<{ text: string; model: string }> {
  const key = Deno.env.get("GEMINI_API_KEY");
  if (!key) throw new Error("nokey");
  const ask = async (model: string, json: boolean) => {
    const plain = !model.startsWith("gemini");
    const contents = plain ? [{ role: "user", parts: [{ text: system }] }, { role: "model", parts: [{ text: "Understood." }] }, ...turns] : turns;
    return await fetch(`${API}/${model}:generateContent`, {
      method: "POST",
      headers: { "content-type": "application/json", "x-goog-api-key": key },
      signal: AbortSignal.timeout(25_000),
      body: JSON.stringify({ ...(plain ? {} : { systemInstruction: { parts: [{ text: system }] } }), contents, generationConfig: { temperature: 0.8, maxOutputTokens: 1500, ...(json && !plain ? { responseMimeType: "application/json" } : {}) } }),
    });
  };
  let models = [...LITE], last = "busy", listed = false;
  for (let i = 0; i < models.length || !listed; i++) {
    if (i >= models.length) {
      // Both small Gemini models are used up: look up which open Gemma model this key can use.
      listed = true;
      const r = await fetch(`${API}?pageSize=200`, { headers: { "x-goog-api-key": key }, signal: AbortSignal.timeout(8_000) }).catch(() => null);
      const all = r?.ok ? (await r.json()).models ?? [] : [];
      models = models.concat(all.filter((m: Sql) => /gemma-4/.test(m.name) && m.supportedGenerationMethods?.includes("generateContent")).map((m: Sql) => m.name.replace("models/", "")).slice(0, 2));
      if (i >= models.length) break;
    }
    try {
      const r = await ask(models[i], true);
      const body = await r.json().catch(() => ({}));
      if (r.ok) {
        const text = (body.candidates?.[0]?.content?.parts ?? []).filter((p: Sql) => !p.thought).map((p: Sql) => p.text ?? "").join("").trim();
        if (text) return { text, model: models[i] };
        last = "empty";
      } else {
        console.log("model", models[i], r.status, String(body.error?.status ?? ""));
        if (r.status === 400 && /API key/i.test(body.error?.message ?? "") || r.status === 401 || r.status === 403) { last = "badkey"; break; }
        last = r.status === 429 ? "used" : "busy";
      }
    } catch (_) { last = "busy"; }
  }
  throw new Error(last);
}

/** The model should answer in JSON. If it did not, what it wrote is still something to say. */
function read(text: string): { say: string; remember: string[]; forget: number[]; ring: { in_minutes: number; why: string; words: string } | null } {
  const from = text.indexOf("{"), to = text.lastIndexOf("}");
  if (from >= 0 && to > from) try {
    const o = JSON.parse(text.slice(from, to + 1));
    if (typeof o.say === "string" && o.say.trim()) return { say: o.say.trim(), remember: Array.isArray(o.remember) ? o.remember.filter((x: unknown) => typeof x === "string" && x.trim()) : [], forget: Array.isArray(o.forget) ? o.forget.filter((x: unknown) => Number.isInteger(x)) : [], ring: o.ring && typeof o.ring === "object" && Number(o.ring.in_minutes) >= 0 && o.ring.words ? o.ring : null };
  } catch (_) { /* falls through */ }
  const said = /"say"\s*:\s*"((?:[^"\\]|\\.)*)/.exec(text);
  return { say: said ? said[1].replace(/\\n/g, " ").replace(/\\(.)/g, "$1") : text.replace(/[{}*#`]/g, "").trim(), remember: [], forget: [], ring: null };
}

const EXCUSE: Record<string, string> = {
  nokey: "I have no brain yet. My AI key has not been put on the server.",
  badkey: "Google refused my AI key. It must be put on the server again.",
  used: "I have used up my free thinking for now. Give me a minute, and if I still say this, I am back tomorrow.",
  busy: "My line to Google is busy. Ask me again in a moment.",
  empty: "I lost my train of thought. Say that again.",
};

async function say(words: string) {
  const [facts, past, calls, spent] = await work(async (q) => [
    await q`select id, words from chairman.fact order by id desc limit 60`,
    await q`select who, words from (select * from chairman.talk order by id desc limit 24) t order by id`,
    await q`select why, words, made_at, answered_at from chairman.call where due_at <= now() order by due_at desc limit 3`,
    await q`select coalesce(sum(n), 0)::int as n from chairman.spent where day = current_date`,
  ]);
  if (spent[0].n >= DAY_LIMIT) return { say: EXCUSE.used, trouble: "used" };
  const now = new Date().toLocaleString("en-GB", { timeZone: "Africa/Freetown", dateStyle: "full", timeStyle: "short" });
  const system = [WHO, `It is ${now} in Freetown.`, facts.length ? `What he has told you before (id: fact):\n${facts.map((f: Sql) => `${f.id}: ${f.words}`).join("\n")}` : "", calls.length ? `Your last calls to him:\n${calls.map((c: Sql) => `${c.answered_at ? "answered" : "not answered"}: ${c.words}`).join("\n")}` : "", SHAPE].filter(Boolean).join("\n\n");
  const turns: { role: string; parts: { text: string }[] }[] = [];
  for (const t of [...past, { who: "gibril", words }]) {
    const role = t.who === "gibril" ? "user" : "model", prev = turns[turns.length - 1];
    if (!prev && role === "model") continue;
    if (prev?.role === role) prev.parts[0].text += `\n${t.words}`; else turns.push({ role, parts: [{ text: t.words }] });
  }
  let got;
  try { got = await think(system, turns); } catch (e) { const why = (e as Error).message; return { say: EXCUSE[why] ?? EXCUSE.busy, trouble: why in EXCUSE ? why : "busy" }; }
  const a = read(got.text), minutes = a.ring ? Math.min(Math.max(Math.round(Number(a.ring.in_minutes)), 1), 60 * 24 * 14) : 0;
  await work(async (q) => {
    await q`insert into chairman.spent (day, model, n) values (current_date, ${got.model}, 1) on conflict (day, model) do update set n = chairman.spent.n + 1`;
    await q`insert into chairman.talk (who, words) values ('gibril', ${words})`;
    await q`insert into chairman.talk (who, words) values ('chairman', ${a.say.slice(0, 6000)})`;
    for (const f of a.remember.slice(0, 4)) await q`insert into chairman.fact (words) values (${f.slice(0, 400)}) on conflict do nothing`;
    if (a.forget.length) await q`delete from chairman.fact where id = any(${a.forget.slice(0, 5)}::bigint[])`;
    if (a.ring) await q`select chairman.ring(${(a.ring.why || "You asked me to call").slice(0, 120)}, ${String(a.ring.words).slice(0, 3000)}, now() + ${minutes} * interval '1 minute')`;
  });
  return { say: a.say, rings_in: minutes || undefined };
}

Deno.serve(async (req) => {
  if (req.method !== "POST") return out({ error: "post" }, 405);
  // deno-lint-ignore no-explicit-any
  let o: any;
  try { const t = await req.text(); if (t.length > 20_000) return out({ error: "long" }, 413); o = JSON.parse(t); } catch (_) { return out({ error: "json" }, 400); }
  try {
    if (o.do === "pair") {
      const h = await hash(String(o.code ?? "").toUpperCase().replace(/[^A-Z0-9]/g, ""));
      const token = Array.from(crypto.getRandomValues(new Uint8Array(32)), (b) => b.toString(16).padStart(2, "0")).join(""), th = await hash(token);
      const ok = await work(async (q) => {
        const used = await q`update chairman.pair set used_at = now() where code_hash = ${h} and used_at is null and expires_at > now() and misses < 10 returning 1`;
        if (!used.length) { await q`update chairman.pair set misses = misses + 1 where used_at is null`; return false; }
        await q`insert into chairman.device (token_hash) values (${th})`;
        return true;
      });
      return ok ? out({ token }) : out({ error: "code" }, 403);
    }
    const token = req.headers.get("x-chairman") ?? "";
    if (!/^[0-9a-f]{64}$/.test(token)) return out({ error: "pair" }, 401);
    const th = await hash(token);
    const known = await work<Sql[]>((q) => q`update chairman.device set seen_at = now() where token_hash = ${th} returning 1`);
    if (!known.length) return out({ error: "pair" }, 401);

    if (o.do === "check") {
      const c = await work<Sql[]>((q) => q`update chairman.call set fetched_at = coalesce(fetched_at, now()) where id = (select id from chairman.call where answered_at is null and due_at <= now() and due_at > now() - interval '3 hours' order by due_at desc limit 1) returning id, why, words`);
      return out({ call: c[0] ?? null, brain: !!Deno.env.get("GEMINI_API_KEY") });
    }
    if (o.do === "answered") {
      if (/^[0-9a-f-]{36}$/.test(String(o.id))) await work((q) => q`update chairman.call set answered_at = coalesce(answered_at, now()) where id = ${o.id}::uuid`);
      return out({ ok: true });
    }
    if (o.do === "talk") return out({ talk: await work((q) => q`select who, words from (select * from chairman.talk order by id desc limit 40) t order by id`) });
    if (o.do === "say") {
      const words = String(o.words ?? "").trim().slice(0, 4000);
      return words ? out(await say(words)) : out({ error: "empty" }, 400);
    }
    return out({ error: "do" }, 400);
  } catch (e) {
    console.log("failed", o?.do, (e as Error).message);
    return out({ error: "server" }, 500);
  }
});
