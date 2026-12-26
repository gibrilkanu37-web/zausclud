// The shop's shelf. Change this file and nothing else: the page builds itself from it.
// pay: a payment link for the whole shop. While it is empty the page asks for an order first.
// Each thing on sale: id, name, price (US dollars), days, what (one or two sentences), get (short list), pic, sample (one line on what the picture is).
window.SHOP = {
  email: "gibrilkanu37@gmail.com",
  pay: "",
  goods: [
    { id: "gate", name: "School fees register with a gate list", price: 110, days: "1 day", pic: "img/gate.jpg", playText: "Try it now",
      play: "https://htmlpreview.github.io/?https://github.com/gibrilkanu37-web/zausclud/blob/main/tools/gate-list/index.html",
      what: "For private schools. See who has paid and who still owes, stop one payment reference being used twice, and print the list for the gate on the first morning of term.",
      get: ["Your school's name, colour and payment line", "Numbered receipts, WhatsApp reminders, a total for each day", "Works without internet. Pupils' names stay on your own device", "Paid once, with no charge per pupil. NLe 2,500 if you pay in Freetown"],
      sample: "Sample. The school and pupils are invented. Other schools may license it too." },
    { id: "leaving", name: "Leaving pay calculator for employers in Sierra Leone", price: 150, days: "1 day", pic: "img/leaving.jpg", playText: "Try it now",
      play: "https://htmlpreview.github.io/?https://github.com/gibrilkanu37-web/zausclud/blob/main/tools/january-2027/index.html",
      what: "The Finance Act 2027 brings a new end-of-service formula. Press reports disagree on it, so this page shows both readings for one worker or a whole staff list. It also compares the 2026 and 2027 payslips.",
      get: ["Your firm's name, colour and contact line", "The formula and tax bands set as your own adviser confirms them", "Corrections until 31 March 2027", "NLe 3,500 if you pay in Freetown"],
      sample: "Sample made from press reports of the Act. Other firms may license it too." },
    { id: "game", name: "A game for your website", price: 45, days: "2 days", pic: "img/game.jpg",
      play: "https://htmlpreview.github.io/?https://github.com/gibrilkanu37-web/zausclud/blob/main/games/yesterblade/index.html",
      what: "Yesterblade: a one-finger sword game where every enemy is you. Break the lanterns today, and tomorrow your own cuts come back at you.",
      get: ["A licence to run it on one site, for good", "Our credit replaced by your name and link", "One file of about 30 KB, with no adverts, trackers or outside code"],
      sample: "The picture is from the real game. Others may license it too." },
    { id: "flyer", name: "Flyer or poster", price: 15, days: "2 days", pic: "img/flyer.jpg",
      what: "One bold design for an event, a menu, an opening or an offer, drawn for you and not taken from a template.",
      get: ["A sharp picture for WhatsApp, Facebook and Instagram", "A PDF for the printer", "One round of changes"],
      sample: "Sample. The food stall is invented." },
    { id: "film", name: "Your year as a film", price: 10, days: "2 days", film: true,
      what: "A 40-second film of what your year really counted: exams, babies, jobs, Sunday pots of rice. You send the numbers.",
      get: ["An upright video with its own music", "Your names, your numbers, one target for next year", "Ready for WhatsApp Status and Reels"],
      sample: "Sample. The family is invented. Tap the film to play it." },
    { id: "data", name: "One-page data report", price: 120, days: "3 working days", pic: "img/report.jpg",
      what: "Your spreadsheet turned into one clear page for a donor, a board or a client: the finding first, every number traceable.",
      get: ["A page that reads well on a phone, and a PDF", "The limits of the data, said openly", "Send it with names removed"],
      sample: "Sample made from public World Bank data." },
    { id: "site", name: "One-page website", price: 60, days: "4 days", pic: "img/site.jpg",
      what: "A page for your business like the one you are looking at: what you sell, what it costs, how to order.",
      get: ["Works on every phone", "Your own pictures, or drawings made for you", "The files are yours to keep"],
      sample: "Sample. It is this shop." }
  ]
};
