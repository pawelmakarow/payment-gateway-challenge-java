import json
import os
import sys
import urllib.request

env = os.environ
API = f"{env['GITHUB_API_URL']}/repos/{env['GITHUB_REPOSITORY']}"
RUN = f"{env['GITHUB_SERVER_URL']}/{env['GITHUB_REPOSITORY']}/actions/runs/{env['GITHUB_RUN_ID']}"
DEPLOY = f"{env['GITHUB_SERVER_URL']}/{env['GITHUB_REPOSITORY']}/actions/workflows/deploy.yml"
MARKER = "<!-- deploy -->"
BOT = "github-actions[bot]"


def call(method, path, payload=None):
    data = json.dumps(payload).encode() if payload is not None else None
    headers = {"Authorization": f"Bearer {env['GH_TOKEN']}", "Accept": "application/vnd.github+json"}
    request = urllib.request.Request(API + path, data, headers, method=method)
    with urllib.request.urlopen(request, timeout=30) as response:
        body = response.read()
    return json.loads(body) if body else None


def comment(pr, lines):
    body = "\n".join([MARKER, *lines])
    posted = [c["id"] for c in call("GET", f"/issues/{pr}/comments?per_page=100")
              if c["user"]["login"] == BOT and c["body"].startswith(MARKER)]
    if posted:
        call("PATCH", f"/issues/comments/{posted[0]}", {"body": body})
    else:
        call("POST", f"/issues/{pr}/comments", {"body": body})


def deploy_box(sha):
    return f"- [ ] **Deploy** `{sha[:7]}`"


def event():
    with open(env["GITHUB_EVENT_PATH"]) as source:
        return json.load(source)


def pull_request():
    if env["GITHUB_EVENT_NAME"] != "issue_comment":
        return None, env["GITHUB_SHA"]
    pr = event()["issue"]["number"]
    return pr, call("GET", f"/pulls/{pr}")["head"]["sha"]


def offer():
    comment(env["PR"], [deploy_box(env["SHA"])])


def target():
    pr, sha = pull_request()
    if pr is not None:
        sender = event()["sender"]["login"]
        if call("GET", f"/collaborators/{sender}/permission")["permission"] not in ("admin", "write"):
            sys.exit(f"Refused: {sender} has no write access")
        comment(pr, [f"⏳ **Deploying** `{sha[:7]}` · [view run]({RUN})"])
    runs = call("GET", f"/actions/workflows/ci.yml/runs?head_sha={sha}&status=success&per_page=1")
    if runs["total_count"] == 0:
        sys.exit(f"Refused: {sha} has no successful ci run")
    with open(env["GITHUB_OUTPUT"], "a") as output:
        output.write(f"sha={sha}\n")


def result():
    pr, sha = pull_request()
    if env["RESULT"] == "success":
        status = f"✅ **Live** on the public instance: `{sha[:7]}`"
        next_step = f"- ↩️ **Roll back:** [run the deploy workflow]({DEPLOY}) on `main`"
    else:
        status = f"❌ **Deploy failed:** `{sha[:7]}`"
        next_step = deploy_box(sha)
    comment(pr, [f"- {status} · [view run]({RUN})", next_step])


{"offer": offer, "target": target, "result": result}[sys.argv[1]]()
