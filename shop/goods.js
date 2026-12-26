// The shop's shelf. Change this file and nothing else: the page builds itself from it.
// pay: a payment link for the whole shop. While it is empty the page asks for an order first.
// Each thing on sale: id, name, price (US dollars), days, what (one or two sentences), get (short list), pic, sample (one line on what the picture is).
window.SHOP = {
  email: "gibrilkanu37@gmail.com",
  pay: "",
  goods: [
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
