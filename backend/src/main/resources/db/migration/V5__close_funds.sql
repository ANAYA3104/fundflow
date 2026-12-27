-- Set when the fund has finished its life. Its records stay, but nothing in it can change any more.
-- Not the same as "closed", which only means that no new investors can join.
ALTER TABLE fund ADD COLUMN ended_on DATE;
