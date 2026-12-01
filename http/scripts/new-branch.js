// Every scenario opens its own branch, so it can run again against the same running app.
const code = "D" + Date.now().toString(36).toUpperCase();
request.variables.set("newBranch", code);
client.global.set("branch", code);
