package anon.commons.digraph;

/**
 * 
 * @param <N>
 */
public abstract class Edge<N extends Node> {
	
	/**
	 * 
	 */
	public N src, tgt;
	
	/**
	 * 
	 */
	protected Digraph<?,?> dig;
	
	/**
	 * 
	 */
	@SuppressWarnings("unused")
	private Edge() {}
	
	/**
	 * 
	 * @param src
	 * @param tgt
	 */
	public Edge(N src, N tgt) {
		this.src = src;
		this.tgt = tgt;
	}
	
	/**
	 * 
	 * @return
	 */
	protected Digraph<?,?> getGraphInstance() {
		return dig;
	}
}
