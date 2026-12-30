from datetime import datetime, timezone
import html
import json
import os
import re
import subprocess
import sys
import urllib.error
import urllib.request


def get_release_info(tag: str) -> dict:
    result = subprocess.run(
        ["gh", "release", "view", tag, "--json", "name,body,url,assets"],
        check=True,
        capture_output=True,
        text=True,
    )
    return json.loads(result.stdout)


def find_apk_url(release: dict) -> str | None:
    for asset in release.get("assets") or []:
        name = asset.get("name") or ""
        if name.endswith(".apk"):
            return asset.get("url")
    return None


def truncate(text: str, limit: int) -> str:
    text = (text or "").strip()
    if len(text) <= limit:
        return text
    suffix = "\n\n*...full changelog available via **Release Notes** below.*"
    lines = text.splitlines()
    kept: list[str] = []
    length = 0
    for line in lines:
        extra = len(line) + (1 if kept else 0)
        if length + extra + len(suffix) > limit:
            if not kept:
                return text[: max(0, limit - len(suffix))].rstrip() + suffix
            return "\n".join(kept).rstrip() + suffix
        kept.append(line)
        length += extra
    return "\n".join(kept)


def _inline_markdown_to_html(text: str) -> str:
    placeholders: list[str] = []

    def stash(html_fragment: str) -> str:
        idx = len(placeholders)
        placeholders.append(html_fragment)
        return f"\x00PH{idx}\x00"

    escaped = html.escape(text)
    escaped = re.sub(
        r"`([^`]+)`",
        lambda m: stash(f"<code>{m.group(1)}</code>"),
        escaped,
    )
    escaped = re.sub(
        r"\[([^\]]+)\]\((https?://[^)\s]+)\)",
        lambda m: stash(f'<a href="{m.group(2)}">{m.group(1)}</a>'),
        escaped,
    )
    escaped = re.sub(r"\*\*([^*]+)\*\*", r"<b>\1</b>", escaped)
    escaped = re.sub(r"__([^_]+)__", r"<b>\1</b>", escaped)
    escaped = re.sub(r"~~([^~]+)~~", r"<s>\1</s>", escaped)
    escaped = re.sub(r"(?<!\w)\*([^\s*][^*]*?[^\s*])\*(?!\w)", r"<i>\1</i>", escaped)

    for idx, fragment in enumerate(placeholders):
        escaped = escaped.replace(f"\x00PH{idx}\x00", fragment)
    return escaped


def markdown_to_telegram_html(text: str) -> str:
    normalized = text.replace("\r\n", "\n").replace("\r", "\n")
    normalized = re.sub(r"<!--.*?-->", "", normalized, flags=re.DOTALL)

    out_lines: list[str] = []
    quote_buf: list[str] = []

    def flush_quote() -> None:
        if quote_buf:
            out_lines.append("<blockquote>" + "\n".join(quote_buf) + "</blockquote>")
            quote_buf.clear()

    for raw_line in normalized.splitlines():
        stripped = raw_line.strip()

        if re.fullmatch(r"[-*_]{3,}", stripped):
            flush_quote()
            continue

        if stripped.startswith(">"):
            content = stripped[1:].strip()
            alert_match = re.fullmatch(r"\[!(NOTE|TIP|IMPORTANT|WARNING|CAUTION)\]", content, flags=re.IGNORECASE)
            if alert_match:
                quote_buf.append(f"<b>{alert_match.group(1).title()}:</b>")
            elif content:
                quote_buf.append(_inline_markdown_to_html(content))
            continue

        flush_quote()

        heading_match = re.match(r"^#{1,6}\s+(.+)$", stripped)
        if heading_match:
            if out_lines and out_lines[-1] != "":
                out_lines.append("")
            heading_text = _inline_markdown_to_html(heading_match.group(1))
            out_lines.append(f"<b>{heading_text}</b>")
            continue

        sub_bullet = re.match(r"^(\s{2,})[-*]\s+(.+)$", raw_line)
        if sub_bullet:
            out_lines.append(f"  ◦ {_inline_markdown_to_html(sub_bullet.group(2).strip())}")
            continue

        bullet = re.match(r"^[-*]\s+(.+)$", stripped)
        if bullet:
            out_lines.append(f"• {_inline_markdown_to_html(bullet.group(1).strip())}")
            continue

        if not stripped:
            if out_lines and out_lines[-1] != "":
                out_lines.append("")
            continue

        out_lines.append(_inline_markdown_to_html(stripped))

    flush_quote()
    return "\n".join(out_lines).strip()


def render_telegram_notes(notes: str, max_len: int) -> str:
    if not notes.strip():
        return "See release notes for details."
    lines = markdown_to_telegram_html(notes.strip()).splitlines()
    suffix = "\n\n<i>...full changelog available via <b>Release Notes</b> below.</i>"
    kept: list[str] = []
    length = 0
    for line in lines:
        extra = len(line) + (1 if kept else 0)
        if length + extra + len(suffix) > max_len:
            if not kept:
                return "See release notes for details."
            # Never leave an unclosed <blockquote>
            while kept and sum(l.count("<blockquote>") - l.count("</blockquote>") for l in kept) > 0:
                kept.pop()
            return "\n".join(kept).rstrip() + suffix
        kept.append(line)
        length += extra
    return "\n".join(kept)


def post_json(url: str, payload: dict) -> None:
    data = json.dumps(payload).encode("utf-8")
    req = urllib.request.Request(
        url,
        data=data,
        headers={
            "Content-Type": "application/json",
            "User-Agent": "Sketchware-Pro-Release-Notifier",
        },
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=20) as resp:
        resp.read()


def notify_telegram(title: str, url: str, notes: str, apk_url: str | None) -> bool:
    bot_token = os.environ.get("TELEGRAM_BOT_TOKEN", "").strip()
    chat_id = os.environ.get("TELEGRAM_CHAT_ID", "").strip()
    topic_id = os.environ.get("TELEGRAM_TOPIC_ID", "").strip()

    if not bot_token or not chat_id:
        print("Skipping Telegram notification (TELEGRAM_BOT_TOKEN or TELEGRAM_CHAT_ID not set).")
        return True

    safe_title = html.escape(title)
    header = f"<b>New Release: {safe_title}</b>\n\n"
    max_notes = 4096 - len(header)
    body = render_telegram_notes(notes, max(200, max_notes))

    buttons: list[dict] = [{"text": "Release Notes", "url": url}]
    if apk_url:
        buttons.append({"text": "Download APK", "url": apk_url})

    payload: dict = {
        "chat_id": chat_id,
        "text": header + body,
        "parse_mode": "HTML",
        "disable_web_page_preview": False,
        "reply_markup": {"inline_keyboard": [buttons]},
    }
    if topic_id:
        payload["message_thread_id"] = int(topic_id)

    try:
        post_json(f"https://api.telegram.org/bot{bot_token}/sendMessage", payload)
        print("Telegram release notification sent.")
        return True
    except urllib.error.HTTPError as err:
        print(f"Telegram notification failed: HTTP {err.code} {err.read().decode('utf-8', 'replace')}", file=sys.stderr)
        return False
    except Exception as err:
        print(f"Telegram notification failed: {err}", file=sys.stderr)
        return False


def notify_discord(title: str, url: str, notes: str, apk_url: str | None) -> bool:
    webhook_url = os.environ.get("DISCORD_WEBHOOK_URL", "").strip()
    if not webhook_url:
        print("Skipping Discord notification (DISCORD_WEBHOOK_URL not set).")
        return True

    avatar_url = os.environ.get(
        "DISCORD_AVATAR_URL",
        "https://raw.githubusercontent.com/Sketchware-Pro/Sketchware-Pro/main/assets/Sketchware-Pro.png",
    ).strip()
    username = os.environ.get("DISCORD_USERNAME", "Sketchware Pro").strip()

    embed: dict = {
        "author": {
            "name": "Sketchware Pro Releases",
            "url": url,
            "icon_url": avatar_url,
        },
        "title": f"New Release: {title}",
        "url": url,
        "description": truncate(notes, 3800) if notes.strip() else "See release notes for details.",
        "color": 0x3DDC84,
        "footer": {
            "text": "Sketchware-Pro • GitHub Releases",
            "icon_url": avatar_url,
        },
        "timestamp": datetime.now(timezone.utc).isoformat(),
    }

    buttons: list[dict] = [
        {
            "type": 2,
            "style": 5,
            "label": "Release Notes",
            "url": url,
        }
    ]
    if apk_url:
        buttons.append(
            {
                "type": 2,
                "style": 5,
                "label": "Download APK",
                "url": apk_url,
            }
        )

    payload: dict = {
        "username": username,
        "avatar_url": avatar_url,
        "embeds": [embed],
        "components": [{"type": 1, "components": buttons}],
    }
    role_id = os.environ.get("DISCORD_PING_ROLE_ID", "1544346343676584106").strip()
    if role_id:
        payload["content"] = f"<@&{role_id}>"
        payload["allowed_mentions"] = {"roles": [role_id]}
    sep = "&" if "?" in webhook_url else "?"
    target_url = f"{webhook_url}{sep}with_components=true" if "with_components=" not in webhook_url else webhook_url
    try:
        post_json(target_url, payload)
        print("Discord release notification sent.")
        return True
    except urllib.error.HTTPError as err:
        print(f"Discord notification failed: HTTP {err.code} {err.read().decode('utf-8', 'replace')}", file=sys.stderr)
        return False
    except Exception as err:
        print(f"Discord notification failed: {err}", file=sys.stderr)
        return False


def main() -> int:
    tag = os.environ["RELEASE_TAG"]
    release = get_release_info(tag)
    title = release.get("name") or tag
    url = release.get("url") or f"https://github.com/{os.environ.get('GITHUB_REPOSITORY', '')}/releases/tag/{tag}"
    notes = release.get("body") or ""
    apk_url = find_apk_url(release)

    tg_ok = notify_telegram(title, url, notes, apk_url)
    dc_ok = notify_discord(title, url, notes, apk_url)
    return 0 if (tg_ok and dc_ok) else 1


if __name__ == "__main__":
    raise SystemExit(main())
