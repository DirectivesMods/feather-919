package net.minecraft.scoreboard;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.scoreboard.criterion.ScoreboardCriterion;
import net.minecraft.scoreboard.team.AbstractTeam;
import net.minecraft.scoreboard.team.Team;
import net.minecraft.text.Formatting;
import net.minecraft.world.saveddata.SavedData;
import net.ornithemc.feather.constants.NbtTypes;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class SavedScoreboardData extends SavedData {
    private static final Logger LOGGER = LogManager.getLogger();
    private Scoreboard scoreboard;
    private NbtCompound nbt;

    public SavedScoreboardData() {
        this("scoreboard");
    }

    public SavedScoreboardData(String string) {
        super(string);
    }

    public void setScoreboard(Scoreboard scoreboard) {
        this.scoreboard = scoreboard;
        if (this.nbt != null) {
            this.readNbt(this.nbt);
        }
    }

    @Override
    public void readNbt(NbtCompound nbt) {
        if (this.scoreboard == null) {
            this.nbt = nbt;
        } else {
            this.readObjectivesFromNbt(nbt.getList("Objectives", NbtTypes.COMPOUND));
            this.readScoresFromNbt(nbt.getList("PlayerScores", NbtTypes.COMPOUND));
            if (nbt.contains("DisplaySlots", NbtTypes.COMPOUND)) {
                this.readDisplaySlotsFromNbt(nbt.getCompound("DisplaySlots"));
            }

            if (nbt.contains("Teams", NbtTypes.LIST)) {
                this.readTeamsFromNbt(nbt.getList("Teams", NbtTypes.COMPOUND));
            }
        }
    }

    protected void readTeamsFromNbt(NbtList nbt) {
        for (int i = 0; i < nbt.size(); i++) {
            NbtCompound nbtCompound = nbt.getCompound(i);
            String string = nbtCompound.getString("Name");
            if (string.length() > 16) {
                string = string.substring(0, 16);
            }

            Team team = this.scoreboard.addTeam(string);
            String string2 = nbtCompound.getString("DisplayName");
            if (string2.length() > 32) {
                string2 = string2.substring(0, 32);
            }

            team.setDisplayName(string2);
            if (nbtCompound.contains("TeamColor", NbtTypes.STRING)) {
                team.setColor(Formatting.byName(nbtCompound.getString("TeamColor")));
            }

            team.setPrefix(nbtCompound.getString("Prefix"));
            team.setSuffix(nbtCompound.getString("Suffix"));
            if (nbtCompound.contains("AllowFriendlyFire", 99)) {
                team.setAllowFriendlyFire(nbtCompound.getBoolean("AllowFriendlyFire"));
            }

            if (nbtCompound.contains("SeeFriendlyInvisibles", 99)) {
                team.setShowFriendlyInvisibles(nbtCompound.getBoolean("SeeFriendlyInvisibles"));
            }

            if (nbtCompound.contains("NameTagVisibility", NbtTypes.STRING)) {
                AbstractTeam.Visibility visibility = AbstractTeam.Visibility.byKey(nbtCompound.getString("NameTagVisibility"));
                if (visibility != null) {
                    team.setNameTagVisibility(visibility);
                }
            }

            if (nbtCompound.contains("DeathMessageVisibility", NbtTypes.STRING)) {
                AbstractTeam.Visibility visibility2 = AbstractTeam.Visibility.byKey(nbtCompound.getString("DeathMessageVisibility"));
                if (visibility2 != null) {
                    team.setDeathMessageVisibility(visibility2);
                }
            }

            this.readTeamMembersFromNbt(team, nbtCompound.getList("Players", NbtTypes.STRING));
        }
    }

    protected void readTeamMembersFromNbt(Team team, NbtList nbt) {
        for (int i = 0; i < nbt.size(); i++) {
            this.scoreboard.addMemberToTeam(nbt.getString(i), team.getName());
        }
    }

    protected void readDisplaySlotsFromNbt(NbtCompound nbt) {
        for (int i = 0; i < 19; i++) {
            if (nbt.contains("slot_" + i, NbtTypes.STRING)) {
                String string = nbt.getString("slot_" + i);
                ScoreboardObjective scoreboardObjective = this.scoreboard.getObjective(string);
                this.scoreboard.setDisplayObjective(i, scoreboardObjective);
            }
        }
    }

    protected void readObjectivesFromNbt(NbtList nbt) {
        for (int i = 0; i < nbt.size(); i++) {
            NbtCompound nbtCompound = nbt.getCompound(i);
            ScoreboardCriterion scoreboardCriterion = ScoreboardCriterion.BY_NAME.get(nbtCompound.getString("CriteriaName"));
            if (scoreboardCriterion != null) {
                String string = nbtCompound.getString("Name");
                if (string.length() > 16) {
                    string = string.substring(0, 16);
                }

                ScoreboardObjective scoreboardObjective = this.scoreboard.createObjective(string, scoreboardCriterion);
                scoreboardObjective.setDisplayName(nbtCompound.getString("DisplayName"));
                scoreboardObjective.setRenderType(ScoreboardCriterion.RenderType.byKey(nbtCompound.getString("RenderType")));
            }
        }
    }

    protected void readScoresFromNbt(NbtList nbt) {
        for (int i = 0; i < nbt.size(); i++) {
            NbtCompound nbtCompound = nbt.getCompound(i);
            ScoreboardObjective scoreboardObjective = this.scoreboard.getObjective(nbtCompound.getString("Objective"));
            String string = nbtCompound.getString("Name");
            if (string.length() > 40) {
                string = string.substring(0, 40);
            }

            ScoreboardScore scoreboardScore = this.scoreboard.getScore(string, scoreboardObjective);
            scoreboardScore.set(nbtCompound.getInt("Score"));
            if (nbtCompound.contains("Locked")) {
                scoreboardScore.setLocked(nbtCompound.getBoolean("Locked"));
            }
        }
    }

    @Override
    public void writeNbt(NbtCompound nbt) {
        if (this.scoreboard == null) {
            LOGGER.warn("Tried to save scoreboard without having a scoreboard...");
        } else {
            nbt.put("Objectives", this.objectivesToNbt());
            nbt.put("PlayerScores", this.scoresToNbt());
            nbt.put("Teams", this.teamsToNbt());
            this.writeDisplaySlots(nbt);
        }
    }

    protected NbtList teamsToNbt() {
        NbtList nbtList = new NbtList();

        for (Team team : this.scoreboard.getTeams()) {
            NbtCompound nbtCompound = new NbtCompound();
            nbtCompound.putString("Name", team.getName());
            nbtCompound.putString("DisplayName", team.getDisplayName());
            if (team.getColor().getId() >= 0) {
                nbtCompound.putString("TeamColor", team.getColor().getName());
            }

            nbtCompound.putString("Prefix", team.getPrefix());
            nbtCompound.putString("Suffix", team.getSuffix());
            nbtCompound.putBoolean("AllowFriendlyFire", team.allowFriendlyFire());
            nbtCompound.putBoolean("SeeFriendlyInvisibles", team.showFriendlyInvisibles());
            nbtCompound.putString("NameTagVisibility", team.getNameTagVisibility().key);
            nbtCompound.putString("DeathMessageVisibility", team.getDeathMessageVisibility().key);
            NbtList nbtList2 = new NbtList();

            for (String string : team.getMembers()) {
                nbtList2.addElement(new NbtString(string));
            }

            nbtCompound.put("Players", nbtList2);
            nbtList.addElement(nbtCompound);
        }

        return nbtList;
    }

    protected void writeDisplaySlots(NbtCompound nbt) {
        NbtCompound nbtCompound = new NbtCompound();
        boolean bl = false;

        for (int i = 0; i < 19; i++) {
            ScoreboardObjective scoreboardObjective = this.scoreboard.getDisplayObjective(i);
            if (scoreboardObjective != null) {
                nbtCompound.putString("slot_" + i, scoreboardObjective.getName());
                bl = true;
            }
        }

        if (bl) {
            nbt.put("DisplaySlots", nbtCompound);
        }
    }

    protected NbtList objectivesToNbt() {
        NbtList nbtList = new NbtList();

        for (ScoreboardObjective scoreboardObjective : this.scoreboard.getObjectives()) {
            if (scoreboardObjective.getCriterion() != null) {
                NbtCompound nbtCompound = new NbtCompound();
                nbtCompound.putString("Name", scoreboardObjective.getName());
                nbtCompound.putString("CriteriaName", scoreboardObjective.getCriterion().getName());
                nbtCompound.putString("DisplayName", scoreboardObjective.getDisplayName());
                nbtCompound.putString("RenderType", scoreboardObjective.getRenderType().getKey());
                nbtList.addElement(nbtCompound);
            }
        }

        return nbtList;
    }

    protected NbtList scoresToNbt() {
        NbtList nbtList = new NbtList();

        for (ScoreboardScore scoreboardScore : this.scoreboard.getScores()) {
            if (scoreboardScore.getObjective() != null) {
                NbtCompound nbtCompound = new NbtCompound();
                nbtCompound.putString("Name", scoreboardScore.getOwner());
                nbtCompound.putString("Objective", scoreboardScore.getObjective().getName());
                nbtCompound.putInt("Score", scoreboardScore.get());
                nbtCompound.putBoolean("Locked", scoreboardScore.isLocked());
                nbtList.addElement(nbtCompound);
            }
        }

        return nbtList;
    }
}
