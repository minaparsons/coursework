package uk.ac.bris.cs.scotlandyard.model;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.annotation.Nonnull;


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
	private static final class MyGameState implements GameState {
		private final GameSetup setup;
		private final ImmutableSet<Piece> remaining;
		private final ImmutableList<LogEntry> log;
		private final Player mrX;
		private final List<Player> detectives;
		private final ImmutableSet<Move> moves;
		private final ImmutableSet<Piece> winner;

		private MyGameState(
				final GameSetup setup,
				final ImmutableSet<Piece> remaining,
				final ImmutableList<LogEntry> log,
				final Player mrX,
				final List<Player> detectives) {
			this.setup = checkNotNull(setup);
			this.remaining = checkNotNull(remaining);
			System.out.println(this.remaining);
			this.log = checkNotNull(log);
			this.mrX = checkNotNull(mrX);
			if (!(mrX.isMrX())) throw new IllegalArgumentException("mrX is not mrX");
			this.detectives = checkNotNull(detectives);
			detectivesConstructor();
			setupConstructor();
			if (calculateTurn(remaining).isEmpty()) { //this means mrX is not in remaining, so it is detectives' turn
				this.moves = getValidMoves(false);
				System.out.println("detective turn");
				System.out.println(this.moves);
			} else {
				this.moves = getValidMoves(true);
				System.out.println("Mr x turb");

			}


			this.winner = calculateWinner();
			System.out.println("Winner = " + this.winner);


		}


		@Override
		@Nonnull
		public GameSetup getSetup() {
			return this.setup;
		}

		private void detectivesConstructor() {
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

		private void setupConstructor() {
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
				throw new IllegalArgumentException("Illegal move" + move);
			return move.accept(new Visitor<>() {

				private Player moveMrX(SingleMove move, Player currentMrX) {
					Player mrXMoved = currentMrX.at(move.destination);
					return mrXMoved.use(move.ticket);
				}

				private ImmutableList<LogEntry> changeTravelLog(SingleMove move, ImmutableList<LogEntry> currentLog) {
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
						if (getSetup().moves.get(index)) {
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

				private List<Player> moveDetective(SingleMove move, Player detective) { //change detective location and update detectives list
					Player detectiveMoved = detective.at(move.destination);
					Player detectiveNew = detectiveMoved.use(move.ticket);
					List<Player> detectivesNew = detectives.stream()
							.filter(d -> !(d.equals(detective)))
							.collect(Collectors.toCollection(ArrayList::new));
					detectivesNew.add(detectiveNew);
					return detectivesNew;
				}

				private ImmutableSet<Piece> updateRemaining(Piece initiator) {
					if (remaining.isEmpty()) { //mrX turn next, add all pieces back to remaining
						ImmutableSet<Piece> remainingNew = ImmutableSet.<Piece>builder()
								.addAll(detectives.stream()
										.map(Player::piece)
										.collect(Collectors.toSet()))
								.add(mrX.piece())
								.build();
						return remainingNew;
					}
					if (initiator.isMrX()) {
						return detectives.stream()
								.map(Player::piece)
								.collect(ImmutableSet.toImmutableSet());
					} else { //removing detective from remaining. If remaining is empty, reset (i.e add all pieces back, it is now mr X's turn).
						ImmutableSet<Piece> remainingNew = remaining.stream()
								.filter(element -> !element.equals(initiator))
								.collect(ImmutableSet.toImmutableSet());
						if (remainingNew.isEmpty()) {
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
						Player mrXNew = moveMrX(move, mrX);
						ImmutableList<LogEntry> logNew = changeTravelLog(move, log);
						ImmutableSet<Piece> remainingNew = updateRemaining(initiator);
						return new MyGameState(getSetup(), remainingNew, logNew, mrXNew, detectives);
					} else {
						Player detective = getPlayerFromPieceHelper(initiator);
						assert detective != null;
						List<Player> detectivesNew = moveDetective(move, detective);
						ImmutableSet<Piece> remainingNew = updateRemaining(initiator);
						Player mrXNew = mrX.give(move.ticket);
						return new MyGameState(getSetup(), remainingNew, log, mrXNew, detectivesNew);

					}
				}

				private MyGameState doubleMove(SingleMove move1, Ticket ticket2, int dest2) {
					//uses helper methods to create intermediate values for travel log and mr X, to ensure both halves of the double move are carried out correctly
					Player mrXFirst = moveMrX(move1, mrX);
					ImmutableList<LogEntry> logFirst = changeTravelLog(move1, log);
					SingleMove move2 = new SingleMove(mrXFirst.piece(), move1.destination, ticket2, dest2);
					Player mrXSecond = moveMrX(move2, mrXFirst);
					ImmutableList<LogEntry> logSecond = changeTravelLog(move2, logFirst);
					Player mrXFinal = mrXSecond.use(DOUBLE);
					ImmutableSet<Piece> remainingNew = updateRemaining(mrX.piece());
					return new MyGameState(getSetup(), remainingNew, logSecond, mrXFinal, detectives);
				}

				@Override
				public GameState visit(DoubleMove move) {
					SingleMove firstMove = new SingleMove(mrX.piece(), mrX.location(), move.ticket1, move.destination1);
					return doubleMove(firstMove, move.ticket2, move.destination2);
				}
			});
		}

		@Override
		@Nonnull
		public Optional<Integer> getDetectiveLocation(Detective detective) {
			List<Integer> locations = this.detectives.stream()
					.filter(player -> player.piece() != detective)
					.map(Player::location)
					.toList();
			if (!getPlayers().contains(detective)) {
				return Optional.empty();
			}
			for (Player p : this.detectives) {
				if (p.piece() == detective) {
					if (locations.contains(p.location()))
						throw new IllegalArgumentException("duplicate location");
					return Optional.of(p.location());

				}
			}
			return Optional.empty();

		}

		private Optional<Player> calculateTurn(ImmutableSet<Piece> remaining) {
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


		private boolean checkMrXCaught() {
			List<Integer> locations = detectives.stream()
					.map(Player::location)
					.toList();
			for (int l : locations) {
				if (l == mrX.location()) {
					return true;
				}


			}
			return false;
		}


		private boolean checkDetectivesCanMove() {
			List<Boolean> results = new ArrayList<>(List.of());
			for (Player d : detectives) {
				if (makeSingleMoves(setup, detectives, d, d.location()).isEmpty()) {
					results.add(false);
				} else {
					results.add(true);
				}
			}
			if (results.contains(true)) {//so this means at least 1 detective has valid moves, so detective turn can continue
				return true;
			} else {
				return false;
			}

		}

		private ImmutableSet<Piece> calculateWinner() {
			if (checkMrXCaught()) {
				return detectivesWin();
			}

			if (log.size() >= setup.moves.size()) {
				return mrXWins();
			}

			boolean isMrXTurn = remaining.contains(mrX.piece());

			if (isMrXTurn) {
				ImmutableSet<Move> mrxMoves = getValidMoves(true);
				if (mrxMoves.isEmpty()) {
					return detectivesWin();
				}
			} else {
				ImmutableSet<Move> detectiveMoves = getValidMoves(false);
				{
					if (detectiveMoves.isEmpty()) {
						return mrXWins();
					}
				}

			}

			boolean anyDetectiveHasTicket = detectives.stream()
					.anyMatch(d -> d.tickets().values().stream().anyMatch(count -> count > 0));
			if (!anyDetectiveHasTicket) {
				return mrXWins();
			}
			return ImmutableSet.of();
		}


		private ImmutableSet<Piece> mrXWins() {
			return ImmutableSet.of(mrX.piece());

		}

		private ImmutableSet<Piece> detectivesWin() {
			return detectives.stream()
					.map(Player::piece)
					.collect(ImmutableSet.toImmutableSet());

		}


		@Override
		@Nonnull
		public ImmutableSet<Move> getAvailableMoves() {
			return winner.isEmpty() ? this.moves : ImmutableSet.of();//if winner exists, no moves available
		}

		private ImmutableSet<Move> getValidMoves(boolean checkMrX) {
			List<Integer> locations = detectives.stream()
					.map(Player::location)
					.toList();
			if (checkMrX) { //mrX's turn, so method returns possible mr X moves
				Set<SingleMove> singleMoves = new HashSet<>(makeSingleMoves(setup, detectives, mrX, mrX.location()));
				singleMoves.removeIf(m -> locations.contains(m.destination));
				Set<DoubleMove> doubles = makeDoubleMoves(setup, detectives, mrX, mrX.location());
				ImmutableSet.Builder<Move> allMoves = ImmutableSet.builder();
				allMoves.addAll(singleMoves);
				allMoves.addAll(doubles);
				ImmutableSet<Move> finalMoves = allMoves.build();
				return finalMoves;


			} else {
				ImmutableSet.Builder<Move> singleMovesAll = ImmutableSet.builder();
				for (Piece detective : this.remaining) {
					Player p = getPlayerFromPieceHelper(detective);
					assert p != null;

					Set<SingleMove> singleMoves = new HashSet<>(makeSingleMoves(setup, detectives, p, p.location()));
					singleMoves.removeIf(m -> m.ticket == SECRET);
					singleMoves.removeIf(m -> m.commencedBy().isMrX());
					singleMoves.removeIf(m -> locations.contains(m.destination));

					singleMovesAll.addAll(singleMoves);
				}

				return singleMovesAll.build();
			}

		}

		private Set<SingleMove> makeSingleMoves(GameSetup setup, List<Player> detectives, Player player, int source) {
			HashSet<SingleMove> singleMoves = new HashSet<>();
			for (int destination : setup.graph.adjacentNodes(source)) {
				for (Player p : detectives) {
					if (p.location() == destination) {
						continue;
					} else {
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


		private Set<DoubleMove> makeDoubleMoves(GameSetup setup, List<Player> detectives, Player player, int source) {
			HashSet<DoubleMove> doubleMoves = new HashSet<>();
			if (mrX.hasAtLeast(DOUBLE, 1) && (getSetup().moves.size() >= getMrXTravelLog().size() + 2)) {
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



