Run the full workflow for Jira ticket $ARGUMENTS:
1. Use the jira-reader agent to get the ticket summary.
2. git checkout main && git pull, then git checkout -b <branch name>.
3. Use the design-fetcher agent with the Stitch links.
4. Use the android-coder agent with the ticket summary + design summary.
5. Commit as "<KEY>: <title>", push the branch, and open a PR with
   `gh pr create` whose body lists what changed and links the Jira ticket.
6. Use the code-reviewer agent on the new PR.
7. Add a Jira comment with the PR link. Report the PR URL to me.
   Stop and ask me if the ticket has no Stitch link or acceptance criteria are unclear.