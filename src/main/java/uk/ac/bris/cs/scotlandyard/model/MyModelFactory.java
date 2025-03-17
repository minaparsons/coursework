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

		private MyModel(
				final GameSetup setup,
				final Player mrX,
				final ImmutableList<Player> detectives) {
					this.observers = ImmutableSet.of();
		}




		@Nonnull
		public Board getCurrentBoard() {
			return null;
		}
		private ImmutableSet<Model.Observer> updateObservers(boolean add, Observer obs) {
			if (obs == null) throw new NullPointerException("cannot be null");
			if (add) { //mrX turn next, add all pieces back to remaining
				ImmutableSet<Model.Observer> observersNew = ImmutableSet.<Observer>builder()
						.addAll(new HashSet<>(observers))
						.add(obs).build();
				return observersNew;

		}
			else {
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

		public void chooseMove(@Nonnull Move move) {
		}

	}
}
