package uk.ac.bris.cs.scotlandyard.model;

import com.google.common.collect.ImmutableList;

import javax.annotation.Nonnull;

import com.google.common.collect.ImmutableSet;
import uk.ac.bris.cs.scotlandyard.model.ScotlandYard.Factory;

import java.util.HashSet;
import java.util.stream.Collectors;


/**
 * cw-model
 * Stage 2: Complete this class
 */
public final class MyModelFactory implements Factory<Model> {


	@Nonnull
	@Override
	public Model build(GameSetup setup,
					   Player mrX,
					   ImmutableList<Player> detectives) {

		// TODO
		return new MyModel(setup, mrX, detectives);
	}

	private final class MyModel implements Model {
		private GameSetup setup;
		private Player mrX;
		private ImmutableList<Player> detectives;
		private ImmutableSet<Model.Observer> observers;
		private Board.GameState board;

		private MyModel(
				final GameSetup setup,
				final Player mrX,
				final ImmutableList<Player> detectives) {
			this.setup = setup;
			this.mrX = mrX;
			this.detectives = detectives;
			this.observers = ImmutableSet.of();
			this.board = new MyGameStateFactory().build(setup, mrX, detectives);
		}

		@Nonnull
		public Board getCurrentBoard() {
			return board;
		}

		private ImmutableSet<Model.Observer> updateObservers(boolean add, Observer obs) {
			if (obs == null) throw new NullPointerException("cannot be null");
			if (add) {
				ImmutableSet<Model.Observer> observersNew = ImmutableSet.<Observer>builder()
						.addAll(new HashSet<>(observers))
						.add(obs).build();
				return observersNew;

			} else {
				ImmutableSet<Model.Observer> observersNew = observers.stream()
						.filter(o -> !o.equals(obs))
						.collect(ImmutableSet.toImmutableSet());
				return observersNew;
			}
		}

		public void registerObserver(@Nonnull Model.Observer observer) {
			if (observer == null) throw new NullPointerException("cannot be null");
			if (observers.contains(observer)) throw new IllegalArgumentException("cannot add observer twice");
			else {
				this.observers = updateObservers(true, observer);
			}
		}

		public void unregisterObserver(@Nonnull Model.Observer observer) {
			if (observer == null) throw new NullPointerException("cannot be null");
			if (!observers.contains(observer)) throw new IllegalArgumentException("can't remove nonexistent observer");
			else {
				this.observers = updateObservers(false, observer);
			}
		}

		@Nonnull
		public ImmutableSet<Model.Observer> getObservers() {
			return this.observers;
		}

		@Override
		public void chooseMove(@Nonnull Move move) {
			if (!getCurrentBoard().getWinner().isEmpty()) {
				throw new IllegalStateException("Game Over already");
			}
			board = board.advance(move);
			if (board.getWinner().isEmpty()) { // game not over so notify observers about move made
				for (Observer observer : observers) {
					observer.onModelChanged(board, Observer.Event.MOVE_MADE);
				}
			}else {
					for (Observer observer : observers) {
						observer.onModelChanged(board, Observer.Event.GAME_OVER); //notify observers about game over
					}
				}
			}

		}
	}





/*The chooseMove(...) method is called when a move has been chosen by the GUI.
 It could call the advance(...) method, check if the game is over, and inform
 the observers about the new state and event similar to the code below:

 TODO Advance the model with move, then notify all observers of what what just happened.
  //  you may want to use getWinner() to determine whether to send out Event.MOVE_MADE or
  Event.GAME_OVER
*/


