[title]: https://github.com/user-attachments/assets/88c20c26-208d-477d-9fd5-f8684a2b5cd9



![PJ's Teams][title]

# Server Admin Guide
Guide for setup and configuration of PJ's Teams.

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

### ![PJ's Enchants](https://github.com/pajamasoft/pjs-media/blob/main/images/title-small.png?raw=true)
Custom enchantment effects introduced in PJ's Enchants are covered by the protection system in PJ's Teams:
- Explosions, fire, and projectiles from enchantments will not destroy blocks on team land or harm animals
#### * Requires at least version 2.2.2

<br><br>

### ![PJ's Mechanics](https://github.com/pajamasoft/pjs-media/blob/main/images/pjmechanics.png?raw=true)
Features introduced in PJ's Mechanics are covered by the protection system in PJ's Teams:
- Team protection is immune to the new throwables added in PJ's Mechanics
- You cannot use the smart harvest mechanic on other team's land
#### * Requires at least version 2.0.1

<br><br>

### ![PJ's Monsters](https://github.com/pajamasoft/pjs-media/blob/main/images/pjmon-title.png?raw=true)
PJ's Monsters does not cause any conflicts with PJ's Teams

