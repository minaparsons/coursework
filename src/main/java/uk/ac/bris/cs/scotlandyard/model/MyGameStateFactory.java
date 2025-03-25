package uk.ac.bris.cs.scotlandyard.model;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.annotation.Nonnull;

import javafx.beans.property.IntegerProperty;
import org.checkerframework.checker.nullness.qual.NonNull;
import uk.ac.bris.cs.scotlandyard.model.Board.GameState;
import uk.ac.bris.cs.scotlandyard.model.Move.*;
import uk.ac.bris.cs.scotlandyard.model.Piece.*;
import uk.ac.bris.cs.scotlandyard.model.ScotlandYard.Factory;
import uk.ac.bris.cs.scotlandyard.model.ScotlandYard.Transport;
import static com.google.common.base.Preconditions.checkNotNull;
import static uk.ac.bris.cs.scotlandyard.model.LogEntry.hidden;
import static uk.ac.bris.cs.scotlandyard.model.LogEntry.reveal;
import static uk.ac.bris.cs.scotlandyard.model.ScotlandYard.Ticket.DOUBLE;
import static uk.ac.bris.cs.scotlandyard.model.ScotlandYard.Ticket.SECRET;

import uk.ac.bris.cs.scotlandyard.model.ScotlandYard.Ticket;


/**
 * cw-model
 * Stage 1: Complete this class
 */
public final class MyGameStateFactory implements Factory<GameState> {

	@Nonnull
	@Override
	public GameState build(
			GameSetup setup,
			Player mrX,
			ImmutableList<Player> detectives) {
		return new MyGameState(setup, ImmutableSet.of(MrX.MRX), ImmutableList.of(), mrX, detectives);
	}

	// TODO
	private final class MyGameState implements GameState {
		private GameSetup setup;
		private ImmutableSet<Piece> remaining;
		private ImmutableList<LogEntry> log;
		private Player mrX;
		private List<Player> detectives;
		private ImmutableSet<Move> moves;
		private ImmutableSet<Piece> winner;

		private MyGameState(
				final GameSetup setup,
				final ImmutableSet<Piece> remaining,
				final ImmutableList<LogEntry> log,
				final Player mrX,
				final List<Player> detectives) {
			this.setup = checkNotNull(setup);
			this.remaining = checkNotNull(remaining);
			System.out.println("remaining in constructor: " + remaining);
			this.log = checkNotNull(log);
			this.mrX = checkNotNull(mrX);
			if (!(mrX.isMrX())) throw new IllegalArgumentException("mrX is not mrX");
			this.detectives = checkNotNull(detectives);
			helperDetectivesConstructor();
			helperSetupConstructor();
			if (helperCalculateTurn(remaining).isEmpty()) { //=no mrx in remaining
				this.moves = getValidMoves(false);
				System.out.println("71 " + this.moves);
			} else {
				this.moves = getValidMoves(true);
				System.out.println("75 " + this.moves);
			}


			this.winner = helperCalculateWinner();
			System.out.println("78 winner = " + this.winner);


		}


		@Override
		@Nonnull
		public GameSetup getSetup() {
			return this.setup;
		}

		private void helperDetectivesConstructor() {
			if (detectives.isEmpty()) throw new IllegalArgumentException("detectives empty");
			for (Player detective : detectives) {
				if (!(detective.isDetective()))
					throw new IllegalArgumentException("detectives list contains wrong piece");
				if (detective.has(SECRET)) throw new IllegalArgumentException("detective has secret ticket");
				if (detective.has(DOUBLE)) throw new IllegalArgumentException("detective has double ticket");
				for (int i = 0; i < detectives.size(); i++) {
					for (int j = i + 1; j < detectives.size(); j++) {
						if (detectives.get(i).equals(detectives.get(j)))
							throw new IllegalArgumentException("duplicate pieces");
						if (detectives.get(i).location() == detectives.get(j).location())
							throw new IllegalArgumentException("location overlap");
					}
				}
			}
		}

		private void helperSetupConstructor() {
			if (setup.moves.isEmpty()) throw new IllegalArgumentException("empty moves");
			if (this.setup.graph.edges().isEmpty()) throw new IllegalArgumentException("empty graph");

		}

		@Override
		@Nonnull
		public ImmutableSet<Piece> getPlayers() {
			ImmutableSet.Builder<Piece> builder = ImmutableSet.builder();
			for (Player detective : this.detectives) {
				builder.add(detective.piece());
			}
			builder.add(this.mrX.piece());
			return builder.build();
		}

		@Override
		@Nonnull
		public GameState advance(Move move) {
			if (!(moves.contains(move)))
				throw new IllegalArgumentException("Illegal move" + move); //if the given move is not in the list of playable moves in the current game state
			return move.accept(new Visitor<>() {

				private Player helperMoveMrX(SingleMove move, Player currentMrX) {
					Player mrXMoved = currentMrX.at(move.destination);
					return mrXMoved.use(move.ticket);
				}

				private ImmutableList<LogEntry> helperChangeTravelLog(SingleMove move, ImmutableList<LogEntry> currentLog) {
					ImmutableList<LogEntry> logNew;
					if (getSetup().moves.size() == 1) {
						if (getSetup().moves.get(0)) {
							logNew = ImmutableList.<LogEntry>builder()
									.addAll(currentLog)
									.add(reveal(move.ticket, move.destination))
									.build();
						} else {
							logNew = ImmutableList.<LogEntry>builder()
									.addAll(currentLog)
									.add(hidden(move.ticket))
									.build();
						}
					} else {
						int index = currentLog.size();
						if (getSetup().moves.get(index)) {//if true then it's a reveal move
							logNew = ImmutableList.<LogEntry>builder()
									.addAll(currentLog)
									.add(reveal(move.ticket, move.destination))
									.build();

						} else {
							logNew = ImmutableList.<LogEntry>builder()
									.addAll(currentLog)
									.add(hidden(move.ticket))
									.build();

						}
					}
					return logNew;
				}

				private List<Player> helperMoveDetective(SingleMove move, Player detective) { //change detective location and update detectives list
					Player detectiveMoved = detective.at(move.destination);
					Player detectiveNew = detectiveMoved.use(move.ticket);
					List<Player> detectivesNew = detectives.stream()
							.filter(d -> !(d.equals(detective)))
							.collect(Collectors.toCollection(ArrayList::new));
					detectivesNew.add(detectiveNew);
					return detectivesNew;
				}

				private ImmutableSet<Piece> helperUpdateRemaining(Piece initiator) {
					if (remaining.isEmpty()) { //mrX turn next, add all pieces back to remaining
						ImmutableSet<Piece> remainingNew = ImmutableSet.<Piece>builder()
								.addAll(detectives.stream()
										.map(Player::piece)
										.collect(Collectors.toSet()))
								.add(mrX.piece())
								.build();
						return remainingNew;
					}
					if (initiator.isMrX()) { //so just been mr X's turn, then remaining should = all detectives only
						return detectives.stream()
								.map(Player::piece)
								.collect(ImmutableSet.toImmutableSet());
					} else { //just been detectives turn, add remaining elements back except the one that's just been. if remaining is empty, restart
						ImmutableSet<Piece> remainingNew = remaining.stream()
								.filter(element -> !element.equals(initiator))
								.collect(ImmutableSet.toImmutableSet());
						if (remainingNew.isEmpty()) {
							//return ImmutableSet.of(mrX.piece());
							ImmutableSet<Piece> remainingNew2 = ImmutableSet.<Piece>builder()
									.addAll(detectives.stream()
											.map(Player::piece)
											.collect(Collectors.toSet()))
									.add(mrX.piece())
									.build();
							return remainingNew2;
						} else {
							return ImmutableSet.copyOf(remainingNew);
						}

					}
				}


				@Override
				public GameState visit(SingleMove move) {
					Piece initiator = move.commencedBy();
					if (initiator.isMrX()) {
						Player mrXNew = helperMoveMrX(move, mrX); //changes his location and uses ticket
						ImmutableList<LogEntry> logNew = helperChangeTravelLog(move, log); //updates the travel log
						ImmutableSet<Piece> remainingNew = helperUpdateRemaining(initiator);
						return new MyGameState(getSetup(), remainingNew, logNew, mrXNew, detectives);
					} else {
						Player detective = getPlayerFromPieceHelper(initiator);
						assert detective != null;
						List<Player> detectivesNew = helperMoveDetective(move, detective);
						ImmutableSet<Piece> remainingNew = helperUpdateRemaining(initiator);
						Player mrXNew = mrX.give(move.ticket);
						return new MyGameState(getSetup(), remainingNew, log, mrXNew, detectivesNew);

					}
				}

				private MyGameState helperDoubleMove(SingleMove move1, Ticket ticket2, int dest2) {
					Player mrXFirst = helperMoveMrX(move1, mrX);
					ImmutableList<LogEntry> logFirst = helperChangeTravelLog(move1, log);
					SingleMove move2 = new SingleMove(mrXFirst.piece(), move1.destination, ticket2, dest2);
					Player mrXSecond = helperMoveMrX(move2, mrXFirst);
					ImmutableList<LogEntry> logSecond = helperChangeTravelLog(move2, logFirst);
					Player mrXFinal = mrXSecond.use(DOUBLE);
					ImmutableSet<Piece> remainingNew = helperUpdateRemaining(mrX.piece());
					return new MyGameState(getSetup(), remainingNew, logSecond, mrXFinal, detectives);
				}

				@Override
				public GameState visit(DoubleMove move) {//loses 3 tickets, double + 2 transport. travel log increases by 2, all detectives still remaining
					SingleMove firstMove = new SingleMove(mrX.piece(), mrX.location(), move.ticket1, move.destination1);

					return helperDoubleMove(firstMove, move.ticket2, move.destination2);
				}
			});
		}

		@Override
		@Nonnull
		public Optional<Integer> getDetectiveLocation(Detective detective) {
			//get all locations except the parameter
			List<Integer> locations = this.detectives.stream()
					.filter(player -> player.piece() != detective) //goes through other detective pieces excluding current one
					.map(Player::location)//return all player.locations() as a list
					.toList();
			if (!getPlayers().contains(detective)) {
				return Optional.empty();
			}
			for (Player p : this.detectives) {
				if (p.piece() == detective) {
					if (p.location() == this.mrX.location() || (locations.contains(p.location())))
						throw new IllegalArgumentException("duplicate location");
					return Optional.of(p.location());

				}
			}
			return Optional.empty();

		}

		private Optional<Player> helperCalculateTurn(ImmutableSet<Piece> remaining) {
			if (remaining.isEmpty()) throw new IllegalArgumentException("empty remaining");
			if (remaining.contains(mrX.piece())) {
				return Optional.of(mrX);
			} else {
				return Optional.empty();
			}
		}


		private Player getPlayerFromPieceHelper(Piece piece) {
			if (getPlayers().contains(piece)) {
				if (mrX.piece() == piece) {
					return mrX;
				}
				for (Player detective : detectives) {
					if ((detective.piece() == piece)) {
						return detective;
					}
				}
			} else {
				return null;
			}
			return null;
		}

		@Override
		@Nonnull
		public Optional<TicketBoard> getPlayerTickets(Piece piece) {
			if (getPlayers().contains(piece)) {
				Player player = getPlayerFromPieceHelper(piece);
				assert player != null;
				ImmutableMap<Ticket, Integer> tickets = player.tickets();
				TicketBoard board = ticket -> tickets.getOrDefault(ticket, 0);
				return Optional.of(board);
			} else {
				return Optional.empty();
			}

		}

		@Override
		@Nonnull
		public ImmutableList<LogEntry> getMrXTravelLog() {
			return this.log;
		}

		@Override
		@Nonnull
		public ImmutableSet<Piece> getWinner() {
			return this.winner;
		}

		private boolean checkMovesLeft() {
			return log.size() != setup.moves.size();
		}

		private boolean helperCheckMrXCaught() {
			//if (helperCalculateTurn(remaining).isEmpty()) { //detective turn
			List<Integer> locations = detectives.stream()
					.map(Player::location)
					.toList();
			for (int l : locations) {
				if (l == mrX.location()) {
					this.moves = ImmutableSet.of(); //then mr x is caught, so game is over, but moves may still be possible so want to ignore them
					System.out.println("344 mr x caught");
					return true;
				}


			}
			//}
			return false;
		}

		private boolean checkDetectivesHaveTickets() {
			return detectives.stream()
					.anyMatch(d -> d.tickets().values().stream().anyMatch(count -> count > 0)); //if true, at least 1 detective has ticket
				/*List<Boolean> results = new ArrayList<>(List.of());
				//for (Player d: detectives) {
				boolean r = detectives.stream()
						.allMatch(d -> d.tickets().values().stream().allMatch(i -> i == 0)); //if true, detective has no tickets
				results.add(r);
				System.out.println("355 boosl" + r + "  " + results);
				if (results.contains(false)) {
					return true;
				} else {
					return false;
				}*/
		}


		private boolean helperCheckDetectivesCanMove() {
			List<Boolean> results = new ArrayList<>(List.of());
			for (Player d : detectives) {
				if (helperMakeSingleMoves(setup, detectives, d, d.location()).isEmpty()) {
					results.add(false); //if there are no moves for a detective, add false to the list
				} else {
					results.add(true);
				} //if there are moves, add true
			}
			if (results.contains(true)) {//so this means at least 1 detective has valid moves, so detectives can move
				System.out.println("363 results= " + results);
				return true;
			} else {
				return false;
			}

			/*System.out.println("350" + getValidMoves(false));
			return !getValidMoves(false).isEmpty();*/
		}

		private boolean helperCheckMrXCanMove() {
			return !getValidMoves(true).isEmpty();
		}

		private ImmutableSet<Piece> helperCalculateWinner() {
			System.out.println("=== helperCalculateWinner ===");
			System.out.println("travel log size: " + log.size());
			System.out.println("total rounds (setup.moves.size): " + setup.moves.size());

			if (helperCheckMrXCaught()) {
				System.out.println("condition met: mrx is caught.");//if mrx caught, detective win
				return helperDetectivesWin();
			}

			if (log.size() >= setup.moves.size()) {
				System.out.println("no moves left. mrx wins."); //no moves left, mrx win
				return helperMrXWins();
			}

			boolean isMrXTurn = remaining.contains(mrX.piece());
			System.out.println("mrx's turn? " + isMrXTurn);// check whose turn it is

			if (isMrXTurn) {
				ImmutableSet<Move> mrxMoves = getValidMoves(true);
				System.out.println("mrx valid moves: " + mrxMoves);
				if (mrxMoves.isEmpty()) {
					System.out.println("mrx no valid moves. detectives win."); //mrx can't move, detectives win
					return helperDetectivesWin();
				}
			} else {
				ImmutableSet<Move> detectiveMoves = getValidMoves(false);
				System.out.println("detectives valid moves: " + detectiveMoves);
				if (detectiveMoves.isEmpty()) {
					System.out.println("detectives no valid moves. mrx wins."); //detectives no valid moves, mrx win
					return helperMrXWins();
				}
			}

			boolean anyDetectiveHasTicket = detectives.stream() //check if detectives have tickets
					.anyMatch(d -> d.tickets().values().stream().anyMatch(count -> count > 0));
			System.out.println("at least one detective has a ticket? " + anyDetectiveHasTicket);
			if (!anyDetectiveHasTicket) {
				System.out.println("no detectives have tickets. mrx wins.");
				return helperMrXWins();
			}

			System.out.println("no game over");
			return ImmutableSet.of();
		}


		private ImmutableSet<Piece> helperMrXWins() {
			return ImmutableSet.of(mrX.piece());

		}

		private ImmutableSet<Piece> helperDetectivesWin() {
			return detectives.stream()
					.map(Player::piece)
					.collect(ImmutableSet.toImmutableSet());

		}


		@Override
		@Nonnull
		public ImmutableSet<Move> getAvailableMoves() {
			return winner.isEmpty() ? this.moves : ImmutableSet.of();//if winner exists no moves available
		}

		private ImmutableSet<Move> getValidMoves(boolean checkMrX) {//true when mrX turn
			List<Integer> locations = detectives.stream()
					.map(Player::location)
					.toList();
			if (checkMrX) { //so get mrX moves

				Set<SingleMove> singleMoves = new HashSet<>(helperMakeSingleMoves(setup, detectives, mrX, mrX.location()));
				singleMoves.removeIf(m -> locations.contains(m.destination));
				Set<DoubleMove> doubles = helperDoubleAgain(setup, detectives, mrX, mrX.location());
				ImmutableSet.Builder<Move> allMoves = ImmutableSet.builder();
				allMoves.addAll(singleMoves);
				allMoves.addAll(doubles);
				//allMoves.addAll(helperCheckandGetDoubles(singleMoves));
				ImmutableSet<Move> finalMoves = allMoves.build();
				return finalMoves;


			} else {
				ImmutableSet.Builder<Move> singleMovesAll = ImmutableSet.builder();
				for (Piece detective : this.remaining) {
					Player p = getPlayerFromPieceHelper(detective);
					assert p != null;

					Set<SingleMove> singleMoves = new HashSet<>(helperMakeSingleMoves(setup, detectives, p, p.location()));
					singleMoves.removeIf(m -> m.ticket == SECRET);
					singleMoves.removeIf(m -> m.commencedBy().isMrX());
					singleMoves.removeIf(m -> locations.contains(m.destination));

					singleMovesAll.addAll(singleMoves);
				}
				ImmutableSet<Move> newMoves = singleMovesAll.build();
				System.out.println("430 detective moves: " + newMoves);
				return newMoves;

			}


		}


		private Set<SingleMove> helperMakeSingleMoves(GameSetup setup, List<Player> detectives, Player player, int source) {
			HashSet<SingleMove> singleMoves = new HashSet<>();
			for (int destination : setup.graph.adjacentNodes(source)) {//source being the current location
				for (Player p : detectives) {
					if (p.location() == destination) {
						continue;
					} else {//checks if adjacent nodes are occupied by a detective
						for (Transport t : Objects.requireNonNull(setup.graph.edgeValueOrDefault(source, destination, ImmutableSet.of()))) {
							if (player.hasAtLeast(t.requiredTicket(), 1)) {
								singleMoves.add(new SingleMove(player.piece(), source, t.requiredTicket(), destination));
							}

						}
					}
					if (player.hasAtLeast(SECRET, 1)) {
						singleMoves.add(new SingleMove(player.piece(), source, SECRET, destination));
					}
				}
			}
			return singleMoves;
		}

		//return singleMoves;


		private Set<DoubleMove> helperMakeDoubleMove(GameSetup setup, List<Player> detectives, Player player, int source) {
			Set<SingleMove> possibleSingles = helperMakeSingleMoves(setup, detectives, player, source);
			HashSet<DoubleMove> possibleDoubles = new HashSet<>();
			boolean occupied = false;
			System.out.println("431" + possibleSingles);
			for (SingleMove move : possibleSingles) {
				System.out.println("432" + move);
				Player intermediateMrX = mrX.use(move.ticket);
				System.out.println("430" + move.ticket);
				Set<SingleMove> nextSingles = helperMakeSingleMoves(setup, detectives, intermediateMrX, move.destination);
				System.out.println("432 next singles = " + nextSingles);
				for (SingleMove m : nextSingles) {
					//System.out.println("433 next single: " + m);
					possibleDoubles.add(new DoubleMove(mrX.piece(), source, move.ticket, move.destination, m.ticket, m.destination));
					System.out.println("434 new possible doubles: " + possibleDoubles);
				}
			}
			System.out.println("477" + possibleDoubles);


			return possibleDoubles;
		}

		private Set<DoubleMove> helperDoubleAgain(GameSetup setup, List<Player> detectives, Player player, int source) {
			HashSet<DoubleMove> doubleMoves = new HashSet<>();
			if (mrX.hasAtLeast(DOUBLE, 1) && (getSetup().moves.size() >= getMrXTravelLog().size() + 2)) {
				boolean occupied = false;
				for (int d : setup.graph.adjacentNodes(source)) {
					for (Player p : detectives) {
						if (p.location() == d) {
							continue;
						} else {
							for (Transport t : Objects.requireNonNull(setup.graph.edgeValueOrDefault(source, d, ImmutableSet.of()))) {
								if (player.hasAtLeast(t.requiredTicket(), 1)) {
									Player intermediateMrX = mrX.use(t.requiredTicket());
									for (int d2 : setup.graph.adjacentNodes(d)) {
										for (Player p2 : detectives) {
											if (p2.location() == d2) {
												continue;
											} else {
												for (Transport t2 : setup.graph.edgeValueOrDefault(d, d2, ImmutableSet.of())) {
													if (intermediateMrX.hasAtLeast(t2.requiredTicket(), 1)) {
														doubleMoves.add(new DoubleMove(mrX.piece(), source, t.requiredTicket(), d, t2.requiredTicket(), d2));
													}

												}
												if (intermediateMrX.hasAtLeast(SECRET, 1)) {
													doubleMoves.add(new DoubleMove(mrX.piece(), source, t.requiredTicket(), d, SECRET, d2));
												}

											}
										}
									}
								}

							}
							if (player.hasAtLeast(SECRET, 1)) {
								Player intermediateMrX = mrX.use(SECRET);
								for (int d2 : setup.graph.adjacentNodes(d)) {
									for (Player p2 : detectives) {
										if (p2.location() == d2) {
											continue;
										} else {
											for (Transport t2 : setup.graph.edgeValueOrDefault(d, d2, ImmutableSet.of())) {
												if (intermediateMrX.hasAtLeast(t2.requiredTicket(), 1)) {
													doubleMoves.add(new DoubleMove(mrX.piece(), source, SECRET, d, t2.requiredTicket(), d2));
												}


											}
											if (intermediateMrX.hasAtLeast(SECRET, 1)) {
												doubleMoves.add(new DoubleMove(mrX.piece(), source, SECRET, d, SECRET, d2));
											}
										}
									}
								}

							}
						}

					}
				}
			}


			return doubleMoves;

		}


	}
}
		//end of MyGameState



		//end of MyGameStateFactory


