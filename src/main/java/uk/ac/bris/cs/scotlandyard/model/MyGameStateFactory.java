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
			this.log = checkNotNull(log);
			this.mrX = checkNotNull(mrX);
			if (!(mrX.isMrX())) throw new IllegalArgumentException("mrX is not mrX");
			this.detectives = checkNotNull(detectives);
			helperDetectivesConstructor();
			helperSetupConstructor();
			this.moves = getValidMoves();
			this.winner = getWinner();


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
			//if (!(moves.contains(move))) throw new IllegalArgumentException("Illegal move"); //if the given move is not in the list of playable moves in the current game state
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
					return remaining.stream()
							.filter(element -> !element.equals(initiator))
							.collect(ImmutableSet.toImmutableSet());
				}


				@Override
				public GameState visit(SingleMove move) {//using anonymous inner classes for visitors
					Piece initiator = move.commencedBy();
					if (initiator.isMrX()) {
						Player mrXNew = helperMoveMrX(move, mrX); //changes his location and uses ticket
						ImmutableList<LogEntry> logNew = helperChangeTravelLog(move, log); //updates the travel log
						return new MyGameState(getSetup(), remaining, logNew, mrXNew, detectives);
					} else {
						Player detective = getPlayerFromPieceHelper(initiator);
						assert detective != null;
						List<Player> detectivesNew = helperMoveDetective(move, detective);
						ImmutableSet<Piece> remainingNew = helperUpdateRemaining(initiator);
						Player mrXNew = mrX.give(move.ticket);
						return new MyGameState(getSetup(), remainingNew, getMrXTravelLog(), mrXNew, detectivesNew);

					}
				}
				private MyGameState helperDoubleMove(MyGameState state, SingleMove move) {
					ImmutableList<LogEntry> logNew = helperChangeTravelLog(move, state.getMrXTravelLog());
					Player mrXNew = helperMoveMrX(move, state.mrX).use(DOUBLE); //moves mr X and uses his double ticket, returns new player
					return new MyGameState(getSetup(), remaining, logNew, mrXNew, detectives);

				}

				@Override
				public GameState visit(DoubleMove move) {//loses 3 tickets, double + 2 transport. travel log increases by 2, all detectives still remaining
					SingleMove firstMove = new SingleMove(mrX.piece(), mrX.location(), move.ticket1, move.destination1);
					MyGameState firstState = (MyGameState) visit(firstMove);
					SingleMove secondMove = new SingleMove(firstState.mrX.piece(), move.destination1, move.ticket2, move.destination2);
					MyGameState secondState = helperDoubleMove(firstState, secondMove);
					return new MyGameState(getSetup(), remaining, secondState.getMrXTravelLog(), secondState.mrX, detectives);
					//basically I create two single moves for each half of the double move, and then use up double ticket after
				}
			});
		}

		@Override
		@Nonnull
		public Optional<Integer> getDetectiveLocation(Detective detective) {
			if (getPlayers().contains(detective)) {
				for (Player player : this.detectives) {
					if (player.piece() == detective) {
						Optional<Integer> result = helperGetDetectiveLocation(detective, player); //return location after checking duplicates
						if (result.isEmpty()) throw new IllegalArgumentException("duplicate location");
						else {
							return Optional.of(player.location());
						}
					}

				}
			} else {
				return Optional.empty();
			}

			return Optional.empty();
		}

		private Optional<Integer> helperGetDetectiveLocation(Detective detective, Player player) {
			int location = player.location();
			if (helperCheckNoDuplicateLocations(detective, location)) {
				return Optional.of(location);
			} else {
				return Optional.empty();
			}

		}

		private boolean helperCheckNoDuplicateLocations(Detective piece, int location) {
			List<Integer> locations = this.detectives.stream()
					.filter(player -> player.piece() != piece) //goes through other detective pieces excluding current one
					.map(Player::location)//return all player.locations() as a list
					.toList();
			if (location == this.mrX.location()) throw new IllegalArgumentException("duplicate location");

			return !locations.contains(location);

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
			return null;
			/*List<Integer> locations = helperGetAllDetectiveLocations();
			if (locations.contains(mrX.location())) {
				return this.remaining;
			}
			if (getMrXTravelLog().size() == getSetup().moves.size()) {
				return ImmutableSet.of(mrX.piece());
			}
			return ImmutableSet.of();*/
		}

		@Override
		@Nonnull
		public ImmutableSet<Move> getAvailableMoves() {
			return this.moves;

		}

		private ImmutableSet<Move> getValidMoves() {
			//Set<SingleMove> singleMoves = Set.of(); //if remaining is empty its mr X's turn
			if (this.remaining.isEmpty()) { //so get mrX moves
				Set<SingleMove> singleMoves = new HashSet<>(helperMakeSingleMoves(setup, detectives, mrX, mrX.location()));
				if (mrX.hasAtLeast(DOUBLE, 1) && (getSetup().moves.size() >= getMrXTravelLog().size() + 2)) {
					Set<DoubleMove> doubleMoves = helperMakeDoubleMoves(setup, detectives, mrX, mrX.location());
					ImmutableSet<Move> newMoves = ImmutableSet.<Move>builder()
							.addAll(doubleMoves)
							.addAll(singleMoves)
							.build();
					//System.out.println(newMoves);
					return newMoves;
				} else {
					ImmutableSet<Move> newMoves = ImmutableSet.<Move>builder()
							.addAll(singleMoves)
							.build();
					//System.out.println(newMoves);
					return newMoves;
				}

			} else {
				ImmutableSet.Builder<Move> singleMovesAll = ImmutableSet.builder();
				for (Piece detective : this.remaining) {
					Player p = getPlayerFromPieceHelper(detective);
                    assert p != null;
                    Set<SingleMove> singleMoves = new HashSet<>(helperMakeSingleMoves(setup, detectives, p, p.location()));
					singleMoves.addAll(helperMakeSingleMoves(setup, detectives, mrX, mrX.location()));//adding single moves for mr X
					singleMovesAll.addAll(singleMoves);
				}
				ImmutableSet<Move> newMoves = singleMovesAll.build();
				return newMoves;

				}


        }
		private List<Integer> helperGetAllDetectiveLocations() {
            return detectives.stream()
                    .map(Player::location)
                    .toList();
		}



		private Set<SingleMove> helperMakeSingleMoves(GameSetup setup, List<Player> detectives, Player player, int source) {
			HashSet<SingleMove> singleMoves = new HashSet<>();
			List<Integer> locations = helperGetAllDetectiveLocations();
			for (int destination : setup.graph.adjacentNodes(source)) {//source being the current location
				System.out.println("line 361" + (locations.contains(destination)));
				if (!(locations.contains(destination))) {  //checks if adjacent nodes are occupied by a detective
					for (Transport t : Objects.requireNonNull(setup.graph.edgeValueOrDefault(source, destination, ImmutableSet.of()))) {
						if (player.hasAtLeast(t.requiredTicket(), 1)) {
							singleMoves.add(new SingleMove(player.piece(), source, t.requiredTicket(), destination));
						}
					}
					if (player.hasAtLeast(SECRET, 1)) {
						singleMoves.add(new SingleMove(player.piece(), source, SECRET, destination));
					}
				}
			}
			return singleMoves;
		}




		private Set<DoubleMove> helperMakeDoubleMoves(GameSetup setup, List<Player> detectives, Player player, int source) {
			int secretTicket = 0;
			HashSet<DoubleMove> doubleMoves = new HashSet<>();
			List<Integer> locations = helperGetAllDetectiveLocations();
				for (int destination : setup.graph.adjacentNodes(source)) {
					if (!(locations.contains(destination))) {//if first adjacent is unoccupied
						for (Transport t : Objects.requireNonNull(setup.graph.edgeValueOrDefault(source, destination, ImmutableSet.of()))) {
							if (player.has(t.requiredTicket()) || player.has(SECRET)) {
								List<Integer> sndDestinations = setup.graph.adjacentNodes(destination).stream()
										.filter(node -> !node.equals(source))
										.toList(); //creating list of sub adjacent nodes, excluding source node
								if (player.has(SECRET) && !(player.has(t.requiredTicket()))) {
									secretTicket += 1; //checking if secret ticket has been considered in first transportation
								}

								for (int sndDestination : sndDestinations) {
									if (!(locations.contains(sndDestination))) { //if sub adjacent nodes are unoccupied
										for (Transport t2 : Objects.requireNonNull(setup.graph.edgeValueOrDefault(destination, sndDestination, ImmutableSet.of()))) {
											if ((t.requiredTicket() == t2.requiredTicket()) && !(player.hasAtLeast(t.requiredTicket(), 2))) {
												continue;
											}
											if (player.has(t2.requiredTicket()) && secretTicket == 0) {//no secret tickets used
												doubleMoves.add(new DoubleMove(player.piece(), source, t.requiredTicket(), destination, t2.requiredTicket(), sndDestination));
											} else if (player.hasAtLeast(SECRET, 2) && secretTicket == 1) {
												doubleMoves.add(new DoubleMove(player.piece(), source, SECRET, destination, SECRET, sndDestination)); //in the case 2 secrets have been used
											} else if (player.has(SECRET) && secretTicket == 0) {
												doubleMoves.add(new DoubleMove(player.piece(), source, t.requiredTicket(), destination, SECRET, sndDestination)); //secret only used in 2nd move
											} else if (player.has(t2.requiredTicket()) && secretTicket == 1) { //this might be redundant but may as well leave it anyway?
												doubleMoves.add(new DoubleMove(player.piece(), source, SECRET, destination, t2.requiredTicket(), sndDestination)); //secret used in 1st but not 2nd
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
		private Set<DoubleMove> helperSecondMakeDoubleMove(GameSetup setup, List<Player> detectives, Player player, int source) {
			List<Integer> locations = helperGetAllDetectiveLocations();
			Set<SingleMove> possibleSingles = helperMakeSingleMoves(setup, detectives, player, source);
			for (SingleMove move : possibleSingles) {
				for (int d : setup.graph.adjacentNodes(move.destination)) {
					if (!locations.contains(d)) {

					}//make single moves again for each possible first move, then find a way to construct double move if this works. Also must check correct ticket numbers in the same way as ive already done, e.g enough secret tickets

				}
			}
		}




		}//end of MyGameState


} //end of MyGameStateFactory


