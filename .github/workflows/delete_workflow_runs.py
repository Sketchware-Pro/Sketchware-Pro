import json
import os
import subprocess
import sys
from collections import defaultdict

PR_EVENTS = {"pull_request", "pull_request_target"}


def gh_api_json(endpoint: str) -> list[dict]:
    result = subprocess.run(
        ["gh", "api", "--paginate", endpoint],
        check=True,
        capture_output=True,
        text=True,
    )
    items: list[dict] = []
    decoder = json.JSONDecoder()
    content = result.stdout
    idx = 0
    while idx < len(content):
        while idx < len(content) and content[idx].isspace():
            idx += 1
        if idx >= len(content):
            break
        obj, idx = decoder.raw_decode(content, idx)
        if isinstance(obj, dict) and "workflow_runs" in obj:
            items.extend(obj["workflow_runs"])
        elif isinstance(obj, list):
            items.extend(obj)
        else:
            items.append(obj)
    return items


def delete_run(repo: str, run_id: int, dry_run: bool) -> bool:
    if dry_run:
        print(f"[dry-run] would delete run {run_id}")
        return True
    result = subprocess.run(
        ["gh", "api", "-X", "DELETE", f"repos/{repo}/actions/runs/{run_id}"],
        capture_output=True,
        text=True,
    )
    if result.returncode == 0:
        print(f"Deleted run {run_id}")
        return True
    print(f"Failed to delete run {run_id}: {result.stderr.strip()}", file=sys.stderr)
    return False


def select_runs_to_delete(
    runs: list[dict],
    current_run_id: int,
    self_workflow_id: int | None,
    keep_branch: int,
    keep_pr: int,
) -> list[dict]:
    to_delete: list[dict] = []
    branch_groups: dict[tuple[int, str], list[dict]] = defaultdict(list)
    pr_groups: dict[tuple[int, str], list[dict]] = defaultdict(list)

    for run in runs:
        run_id = run["id"]
        if run_id == current_run_id:
            continue
        if run.get("status") != "completed":
            continue

        workflow_id = run.get("workflow_id")
        path = run.get("path") or ""
        is_self = (
            (self_workflow_id is not None and workflow_id == self_workflow_id)
            or path.endswith("DeleteWorkflowRuns.yml")
        )
        if is_self:
            to_delete.append(run)
            continue

        branch = run.get("head_branch") or ""
        event = run.get("event") or ""
        if event in PR_EVENTS:
            head_repo = (run.get("head_repository") or {}).get("full_name") or ""
            key = (workflow_id, f"{head_repo}:{branch}")
            pr_groups[key].append(run)
        else:
            key = (workflow_id, branch)
            branch_groups[key].append(run)

    sort_key = lambda r: (r.get("created_at", ""), r.get("id", 0))

    for group in pr_groups.values():
        group.sort(key=sort_key, reverse=True)
        to_delete.extend(group[keep_pr:])

    for group in branch_groups.values():
        group.sort(key=sort_key, reverse=True)
        to_delete.extend(group[keep_branch:])

    return to_delete


def main() -> int:
    repo = os.environ["GITHUB_REPOSITORY"]
    current_run_id = int(os.environ["GITHUB_RUN_ID"])
    keep_branch = int(os.environ.get("KEEP_BRANCH_RUNS", "3"))
    keep_pr = int(os.environ.get("KEEP_PR_RUNS", "1"))
    dry_run = os.environ.get("DRY_RUN", "false").lower() == "true"

    runs = gh_api_json(f"repos/{repo}/actions/runs?per_page=100")
    self_workflow_id = next(
        (r.get("workflow_id") for r in runs if r.get("id") == current_run_id),
        None,
    )

    to_delete = select_runs_to_delete(
        runs=runs,
        current_run_id=current_run_id,
        self_workflow_id=self_workflow_id,
        keep_branch=keep_branch,
        keep_pr=keep_pr,
    )

    print(
        f"Scanned {len(runs)} runs; deleting {len(to_delete)} "
        f"(keep_branch={keep_branch}, keep_pr={keep_pr}, dry_run={dry_run})."
    )

    failures = 0
    for run in to_delete:
        if not delete_run(repo, run["id"], dry_run=dry_run):
            failures += 1

    if failures:
        print(f"Completed with {failures} deletion failure(s).", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
