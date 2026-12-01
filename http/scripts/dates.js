// Branch times are local date-times; the demo branches use Europe/Warsaw, so run the requests on a computer in that time zone.
const pad = n => String(n).padStart(2, "0");
const date = d => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
const at10 = days => {
    const d = new Date();
    d.setDate(d.getDate() + days);
    return `${date(d)}T10:00`;
};
const now = new Date();
const inAWeek = new Date();
inAWeek.setDate(inAWeek.getDate() + 7);

request.variables.set("today", date(now));
request.variables.set("inAWeek", date(inAWeek));
request.variables.set("thisMinute", `${date(now)}T${pad(now.getHours())}:${pad(now.getMinutes())}`);
request.variables.set("tomorrowAt10", at10(1));
request.variables.set("inTwoDaysAt10", at10(2));
request.variables.set("inThreeDaysAt10", at10(3));
