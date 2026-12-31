# Publishing news and community entries (no database needed)

Edit these two files on GitHub (they are served by GitHub Pages):

- `docs/news.json`: one announcement, newest id wins. Example:
  `[{"id": 1, "title": "New version", "body": "Please update the app."}]`
  Raise `id` for every new announcement. Phones show each id once.
- `docs/community.json`: apps and sites confirmed as missing from the list:
  `[{"name": "Example Bet", "package_name": "com.example.bet", "domain": "examplebet.com"}]`

Reports arrive wherever people send them (WhatsApp or email). Check an item, then add it here.
