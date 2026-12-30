[title]: https://github.com/user-attachments/assets/88c20c26-208d-477d-9fd5-f8684a2b5cd9



![PJ's Teams][title]

<div align="center">
     
# Server Admin Guide
Guide for setup and configuration of PJ's Teams.

<div align="left">
     
<br><br>

## Installation
PJ's Teams does not need any default setup and will work out of the box. Still, review this checklist to make sure things will function properly:
1. Ensure your default world is still named "world". If you have changed it, update **mainWorldName** in **config.yml**

<br><br>

## Permissions
| Permission | Description |
| --- | --- |
| pjteams.admin | Grants access to the in-game admin menu. Server operators do not need this permission. |

<br><br>
As an admin, you will gain access to the **Admin Menu** icon on the Teams Main Menu:
<br><br>

<p align="center">
<img width="648" height="185" alt="image" src="https://github.com/user-attachments/assets/3c38c556-5f17-42f9-bef3-229b78333a83" />

<br><br>

## Admin Menu
The Admin Menu allows you to configure PJ's Teams while in-game. There are only a few configuration options currently available, and some can only be modified in the plugin's **config.yml**.

| Configuration Option | Description | Default Value | Editable in GUI |
| --- | --- | --- | --- |
| enableChatModeration | Enables viewing of other teams' Team and Private chats | false | ✅ |
| maxNumTeams | Maximum number of teams the server will allow | Unlimited | ✅ |
| maxRanksPerTeam | Maximum number of ranks a team is allowed to create | 9 | ❌ |
| maxMembersPerTeam | Maximum number of players a team can have | 24 | ✅ |
| startingNumberOfClaims | Number of claims a team gets before adding any members | 9 | ✅ |
| maxClaimsPerTeam | Max number of claims a team can gain by inviting new members or purchasing upgrades | 256 Chunks | ✅ |
| claimsPerNewMember | Number of new available claims a team will gain when a new player joins | 9 | ✅ |
| mainWorldName | World name that the plugin will use for claims and BlueMap | "world" | ❌ |
| startingNumberOfWarps | How many Team Warps a team starts with when created | 3 | ✅ |
| costPerAdditionalClaim | How much it costs members of a team to purchase more claims | 100 Emeralds | ❌ |
| warpsPerNewMember | How many Team Warps a team will gain when a player is added | 1 | ✅ |

<br><br>

<p align="center">
<img width="523" height="375" alt="image" src="https://github.com/user-attachments/assets/9bbdcdf2-b193-4d47-a921-0ab7cabbcafd" />
<p align="center">
     The Admin Menu may be expanded in the future

<br><br>

## Compatibility with other PJ's plugins
If you are using my other plugins, be sure to use the following versions to ensure the Teams protection system properly blocks any kind of griefing:
-  PJ's Enchants, v2.2.2 or higher
-  PJ's Mechanics, v2.0.1 or higher


