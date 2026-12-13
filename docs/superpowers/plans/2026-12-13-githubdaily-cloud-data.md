# GitHubDaily Cloud Data Pipeline Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Publish one structured JSON snapshot per day so QQ email, the website, and the Android app all show the same 15 GitHub projects.

**Architecture:** Extend the existing private `HY-hyden/github-daily-report` workflow to generate `latest.json` and dated history files. The workflow writes those files to a public data repository through a write-only SSH deploy key. No secrets or user data enter the public repository.

**Tech Stack:** Python 3.12 standard library, GitHub Actions, GitHub Search API, DeepSeek API, QQ SMTP, Git/SSH deploy key.

**Spec:** `D:/AndroidProjects/GitHubDaily/docs/superpowers/specs/2026-12-13-githubdaily-design.md`

## Global Constraints

- Do not commit any API key, QQ authorization code, or user data.
- Public data repository: `HY-hyden/github-daily-data`.
- Private workflow repository: `HY-hyden/github-daily-report`.
- Report contains exactly 15 items.
- `schema_version` is `1`.
- Schedule is `0 1 * * *` UTC, which is 09:00 Asia/Shanghai.
- Public data paths: `latest.json` and `history/YYYY-MM-DD.json`.
- Email and JSON must be generated from the same report content.

---

### Task 1: Create the public data repository and write-only deploy key

**Files:**
- Create outside Git: `C:\Users\19594\AppData\Local\Temp\github-daily-data-ed25519`
- Repository: `HY-hyden/github-daily-data`

**Interfaces:**
- Consumes: GitHub CLI authentication as `HY-hyden`.
- Produces: Public repository URL and secret `DATA_REPO_SSH_KEY` in `HY-hyden/github-daily-report`.

- [ ] **Step 1: Create the public repository**

Run:

```powershell
gh repo create HY-hyden/github-daily-data --public --description "Public JSON snapshots for GitHubDaily"
```

Expected: repository created successfully.

- [ ] **Step 2: Generate a dedicated deploy key**

Run:

```powershell
ssh-keygen -t ed25519 -f "C:\Users\19594\AppData\Local\Temp\github-daily-data-ed25519" -N '""' -C "github-daily-report-actions"
```

Expected: public and private key files created.

- [ ] **Step 3: Add the public key as a write-enabled deploy key**

Run:

```powershell
gh repo deploy-key add "C:\Users\19594\AppData\Local\Temp\github-daily-data-ed25519.pub" --repo HY-hyden/github-daily-data --title "github-daily-report-actions" --allow-write
```

Expected: deploy key added with write access.

- [ ] **Step 4: Store the private key as an Actions secret**

Run:

```powershell
$key = Get-Content -LiteralPath "C:\Users\19594\AppData\Local\Temp\github-daily-data-ed25519" -Raw
gh secret set DATA_REPO_SSH_KEY --repo HY-hyden/github-daily-report --body $key
```

Expected: secret listed by `gh secret list`.

- [ ] **Step 5: Securely remove the temporary private key**

Run:

```powershell
Remove-Item -LiteralPath "C:\Users\19594\AppData\Local\Temp\github-daily-data-ed25519" -Force
Remove-Item -LiteralPath "C:\Users\19594\AppData\Local\Temp\github-daily-data-ed25519.pub" -Force
```

Expected: temporary key files no longer exist.

- [ ] **Step 6: Verify the deploy key and secret**

Run:

```powershell
gh repo deploy-key list --repo HY-hyden/github-daily-data
gh secret list --repo HY-hyden/github-daily-report
```

Expected: deploy key titled `github-daily-report-actions` and secret `DATA_REPO_SSH_KEY` exist.

### Task 2: Generate structured JSON snapshots from the report

**Files:**
- Modify: `daily_report.py`
- Create: `tests/test_payload.py`

**Interfaces:**
- Consumes: `candidates: list[dict]`, `plain_report: str`, `html_report: str`, `date_text: str`, `source_note: str`
- Produces: `build_payload(...) -> dict`, `write_data_files(payload: dict, date_text: str) -> None`

- [ ] **Step 1: Write the failing payload test**

Create `tests/test_payload.py`:

```python
import json
import tempfile
import unittest
from pathlib import Path
from daily_report import build_payload, write_data_files


class PayloadTest(unittest.TestCase):
    def test_payload_contains_15_items_and_report(self):
        candidates = [
            {
                "full_name": f"owner/repo-{i}",
                "stars": 1000 + i,
                "language": "Rust",
                "description": f"desc {i}",
                "url": f"https://github.com/owner/repo-{i}",
                "readme": "readme",
            }
            for i in range(1, 16)
        ]
        payload = build_payload(
            candidates,
            "纯文本日报",
            "<html>HTML 日报</html>",
            "2026-12-13",
            "GitHub Search 备用搜索源",
        )
        self.assertEqual(payload["schema_version"], 1)
        self.assertEqual(payload["date"], "2026-12-13")
        self.assertEqual(len(payload["items"]), 15)
        self.assertEqual(payload["items"][0]["rank"], 1)
        self.assertEqual(payload["report_text"], "纯文本日报")
        self.assertEqual(payload["report_html"], "<html>HTML 日报</html>")

    def test_write_data_files_creates_latest_and_history(self):
        payload = {
            "schema_version": 1,
            "date": "2026-12-13",
            "generated_at": "2026-12-13T09:00:00+08:00",
            "source_note": "source",
            "report_text": "text",
            "report_html": "<html></html>",
            "items": [],
        }
        with tempfile.TemporaryDirectory() as tmp:
            old = Path.cwd()
            try:
                import os
                os.chdir(tmp)
                write_data_files(payload, "2026-12-13")
                latest = json.loads(Path("data/latest.json").read_text(encoding="utf-8"))
                history = json.loads(Path("data/history/2026-12-13.json").read_text(encoding="utf-8"))
                self.assertEqual(latest["date"], "2026-12-13")
                self.assertEqual(history["date"], "2026-12-13")
            finally:
                os.chdir(old)


if __name__ == "__main__":
    unittest.main()
```

- [ ] **Step 2: Run the test to verify it fails**

Run:

```powershell
python -m unittest tests.test_payload -v
```

Expected: import/name failure because the functions or test package do not exist yet.

- [ ] **Step 3: Add the payload implementation**

In `daily_report.py`, add `from pathlib import Path` and implement:

```python
def build_payload(candidates, plain_report, html_report, date_text, source_note):
    return {
        "schema_version": 1,
        "date": date_text,
        "generated_at": datetime.now(TZ).isoformat(),
        "source_note": source_note,
        "report_text": plain_report,
        "report_html": html_report,
        "items": [
            {
                "id": repo["full_name"],
                "rank": index,
                "full_name": repo["full_name"],
                "url": repo["url"],
                "stars": repo["stars"],
                "language": repo["language"],
                "description": repo["description"],
            }
            for index, repo in enumerate(candidates, 1)
        ],
    }


def write_data_files(payload, date_text):
    data_dir = Path("data")
    history_dir = data_dir / "history"
    history_dir.mkdir(parents=True, exist_ok=True)
    serialized = json.dumps(payload, ensure_ascii=False, indent=2)
    (data_dir / "latest.json").write_text(serialized, encoding="utf-8")
    (history_dir / f"{date_text}.json").write_text(serialized, encoding="utf-8")
```

Update `main()` so that after generating `plain_report` and `html_report`, it calls:

```python
payload = build_payload(candidates, plain_report, html_report, date_text, source_note)
write_data_files(payload, date_text)
```

- [ ] **Step 4: Make the tests package importable**

Create `tests/__init__.py` as an empty file.

- [ ] **Step 5: Run the tests**

Run:

```powershell
python -m unittest tests.test_payload -v
```

Expected: 2 tests pass.

- [ ] **Step 6: Commit**

Run:

```powershell
git add daily_report.py tests/__init__.py tests/test_payload.py
git commit -m "feat: write structured daily data snapshot"
```

### Task 3: Publish snapshots to the public data repository

**Files:**
- Modify: `.github/workflows/daily-report.yml`

**Interfaces:**
- Consumes: `data/latest.json`, `data/history/YYYY-MM-DD.json`, secret `DATA_REPO_SSH_KEY`.
- Produces: commits in `HY-hyden/github-daily-data`.

- [ ] **Step 1: Add the SSH and publish steps after the Python report step**

Append these workflow steps:

```yaml
      - name: Configure deploy key
        run: |
          mkdir -p ~/.ssh
          printf '%s\n' "${{ secrets.DATA_REPO_SSH_KEY }}" > ~/.ssh/id_ed25519
          chmod 600 ~/.ssh/id_ed25519
          ssh-keyscan github.com >> ~/.ssh/known_hosts

      - name: Publish JSON data
        run: |
          rm -rf data-repo
          git clone git@github.com:HY-hyden/github-daily-data.git data-repo
          cp data/latest.json data-repo/latest.json
          mkdir -p data-repo/history
          cp data/history/*.json data-repo/history/
          cd data-repo
          git config user.name "github-actions[bot]"
          git config user.email "41898282+github-actions[bot]@users.noreply.github.com"
          git add latest.json history
          if git diff --cached --quiet; then
            echo "No data changes"
          else
            git commit -m "data: update GitHubDaily snapshot"
            git push
          fi
```

- [ ] **Step 2: Run a manual workflow**

Run:

```powershell
gh workflow run daily-report.yml --repo HY-hyden/github-daily-report --ref main
gh run list --repo HY-hyden/github-daily-report --limit 1
```

Expected: workflow completes successfully.

- [ ] **Step 3: Verify the public JSON**

Run:

```powershell
Invoke-RestMethod -Uri 'https://raw.githubusercontent.com/HY-hyden/github-daily-data/main/latest.json' -TimeoutSec 30 | Select-Object schema_version,date
```

Expected: `schema_version=1` and today's date.

### Task 4: End-to-end acceptance

**Files:**
- No code changes.

**Interfaces:**
- Consumes: public `latest.json`.
- Produces: verified cloud data contract.

- [ ] **Step 1: Verify history file**

Run:

```powershell
$date = (Get-Date).ToString('yyyy-MM-dd')
Invoke-RestMethod -Uri "https://raw.githubusercontent.com/HY-hyden/github-daily-data/main/history/$date.json" -TimeoutSec 30 | Select-Object date
```

Expected: today's date.

- [ ] **Step 2: Verify no secrets are present**

Run:

```powershell
$raw = Invoke-WebRequest -UseBasicParsing -Uri 'https://raw.githubusercontent.com/HY-hyden/github-daily-data/main/latest.json'
$raw.Content | Select-String -Pattern 'sk-|AUTH_CODE|DEEPSEEK|QQ_EMAIL'
```

Expected: no matches.

- [ ] **Step 3: Commit the plan status**

No commit required; record completion in the execution log.
