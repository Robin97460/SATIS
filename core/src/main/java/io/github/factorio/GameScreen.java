package io.github.factorio;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class GameScreen implements Screen {
    private static final int MAP_WIDTH = 40;
    private static final int MAP_HEIGHT = 40;
    private static final int CELL_SIZE = 32;
    private static final float TICK_DURATION = 0.5f;
    private static final int REMOVE_HOTKEY = Input.Keys.DEL;

    private final Game game;
    private OrthographicCamera camera;
    private ScreenViewport worldViewport;
    private ShapeRenderer shapeRenderer;

    private Stage uiStage;
    private BitmapFont font;
    private Texture buttonUp;
    private Texture buttonOver;
    private Texture buttonDown;
    private Texture tooltipBackground;

    private Label hudLabel;
    private Label inventoryLabel;
    private Label tierLabel;
    private Label recipeTitleLabel;
    private Label endLabel;
    private Table tooltipTable;
    private Table recipeTable;
    private Table buildTable;
    private Table hqTable;
    private TextButton upgradeTier1Button;
    private TextButton upgradeTier2Button;
    private TextButton removeToolButton;

    private Tile[][] tiles;
    private Building[][] buildingGrid;
    private BeltCell[][] belts;
    private final Array<Building> buildings = new Array<>();
    private HqBuilding hq;

    private Direction selectedDirection = Direction.RIGHT;
    private BuildingType selectedType = BuildingType.MINE;
    private ToolMode toolMode = ToolMode.BUILD;
    private Building selectedBuilding;

    private float tickAccumulator;

    private final List<Recipe> constructorRecipes = new ArrayList<>();
    private final List<Recipe> assemblerRecipes = new ArrayList<>();
    private Recipe smelterRecipe;

    private final Map<ResourceType, Integer> tier1Cost = new EnumMap<>(ResourceType.class);
    private final Map<ResourceType, Integer> tier2Cost = new EnumMap<>(ResourceType.class);

    private enum ToolMode {
        BUILD,
        SELECT,
        REMOVE
    }

    public GameScreen(Game game) {
        this.game = game;
    }

    @Override
    public void show() {
        font = new BitmapFont();
        font.getData().setScale(0.95f);

        buttonUp = createTexture(new Color(0.18f, 0.35f, 0.36f, 1f));
        buttonOver = createTexture(new Color(0.24f, 0.45f, 0.46f, 1f));
        buttonDown = createTexture(new Color(0.12f, 0.25f, 0.26f, 1f));
        tooltipBackground = createTexture(new Color(0.05f, 0.06f, 0.08f, 0.9f));

        uiStage = new Stage(new ScreenViewport());
        buildUi();

        camera = new OrthographicCamera();
        worldViewport = new ScreenViewport(camera);
        worldViewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
        camera.position.set((MAP_WIDTH * CELL_SIZE) / 2f, (MAP_HEIGHT * CELL_SIZE) / 2f, 0f);
        camera.update();

        shapeRenderer = new ShapeRenderer();
        initMap();
        initRecipes();
        initCosts();

        InputMultiplexer multiplexer = new InputMultiplexer();
        multiplexer.addProcessor(uiStage);
        multiplexer.addProcessor(new GameInput());
        Gdx.input.setInputProcessor(multiplexer);
    }

    @Override
    public void render(float delta) {
        updateCamera(delta);
        updateTick(delta);
        updateHud();
        updateInventoryPanel();
        updateUpgradeButtons();
        updateTooltip();

        ScreenUtils.clear(0.04f, 0.05f, 0.06f, 1f);

        shapeRenderer.setProjectionMatrix(camera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        renderTiles();
        renderBelts();
        renderBuildings();
        renderBuildingIoMarkers();
        renderBeltItems();
        renderSelection();
        renderGhost();
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        renderBeltDirections();
        renderGrid();
        shapeRenderer.end();

        uiStage.act(delta);
        uiStage.draw();
    }

    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) return;
        worldViewport.update(width, height, false);
        uiStage.getViewport().update(width, height, true);
    }

    @Override
    public void pause() {
    }

    @Override
    public void resume() {
    }

    @Override
    public void hide() {
        Gdx.input.setInputProcessor(null);
    }

    @Override
    public void dispose() {
        if (uiStage != null) uiStage.dispose();
        if (font != null) font.dispose();
        if (shapeRenderer != null) shapeRenderer.dispose();
        if (buttonUp != null) buttonUp.dispose();
        if (buttonOver != null) buttonOver.dispose();
        if (buttonDown != null) buttonDown.dispose();
        if (tooltipBackground != null) tooltipBackground.dispose();
    }

    private void initMap() {
        tiles = new Tile[MAP_WIDTH][MAP_HEIGHT];
        buildingGrid = new Building[MAP_WIDTH][MAP_HEIGHT];
        belts = new BeltCell[MAP_WIDTH][MAP_HEIGHT];
        for (int x = 0; x < MAP_WIDTH; x++) {
            for (int y = 0; y < MAP_HEIGHT; y++) {
                tiles[x][y] = new Tile(TileType.EMPTY);
            }
        }

        fillDeposit(5, 26, 5, 5, TileType.IRON_DEPOSIT);
        fillDeposit(16, 26, 5, 5, TileType.COPPER_DEPOSIT);
        fillDeposit(28, 28, 6, 6, TileType.BLOCKED);
        fillDeposit(26, 20, 10, 2, TileType.BLOCKED);

        placeHq(6, 6);
    }

    private void initRecipes() {
        constructorRecipes.clear();
        assemblerRecipes.clear();

        constructorRecipes.add(new Recipe("iron_plate", "Plaque de fer", mapOf(ResourceType.IRON_ORE, 1), ResourceType.IRON_PLATE, 1, 1.0f, 0));
        constructorRecipes.add(new Recipe("copper_wire", "Fil de cuivre", mapOf(ResourceType.COPPER_ORE, 1), ResourceType.COPPER_WIRE, 1, 1.0f, 0));
        constructorRecipes.add(new Recipe("gear", "Engrenage", mapOf(ResourceType.IRON_PLATE, 2), ResourceType.GEAR, 1, 1.5f, 0));
        constructorRecipes.add(new Recipe("gold_part", "Piece doree", mapOf(ResourceType.GOLD_INGOT, 1), ResourceType.GOLD_PART, 1, 1.5f, 1));

        assemblerRecipes.add(new Recipe("basic_circuit", "Circuit basique", mapOf(ResourceType.COPPER_WIRE, 2, ResourceType.IRON_PLATE, 1), ResourceType.BASIC_CIRCUIT, 1, 2.0f, 1));
        assemblerRecipes.add(new Recipe("mech_module", "Module mecanique", mapOf(ResourceType.GEAR, 1, ResourceType.IRON_PLATE, 1), ResourceType.MECH_MODULE, 1, 2.0f, 1));
        assemblerRecipes.add(new Recipe("control_core", "Noyau de commande", mapOf(ResourceType.BASIC_CIRCUIT, 1, ResourceType.GOLD_PART, 1), ResourceType.CONTROL_CORE, 1, 2.5f, 2));
        assemblerRecipes.add(new Recipe("advanced_part", "Piece avancee", mapOf(ResourceType.CONTROL_CORE, 1, ResourceType.MECH_MODULE, 1), ResourceType.ADVANCED_PART, 1, 3.0f, 2));

        smelterRecipe = new Recipe("gold_ingot", "Lingot d'or", mapOf(ResourceType.GOLD_ORE, 1), ResourceType.GOLD_INGOT, 1, 1.5f, 1);
    }

    private void initCosts() {
        tier1Cost.clear();
        tier2Cost.clear();
        tier1Cost.put(ResourceType.IRON_PLATE, 10);
        tier1Cost.put(ResourceType.COPPER_WIRE, 10);
        tier1Cost.put(ResourceType.GEAR, 5);

        tier2Cost.put(ResourceType.GOLD_PART, 6);
        tier2Cost.put(ResourceType.BASIC_CIRCUIT, 6);
        tier2Cost.put(ResourceType.MECH_MODULE, 4);
    }

    private void buildUi() {
        Label.LabelStyle labelStyle = new Label.LabelStyle(font, Color.WHITE);

        hudLabel = new Label("", labelStyle);
        tierLabel = new Label("", new Label.LabelStyle(font, new Color(0.7f, 0.82f, 0.84f, 1f)));
        inventoryLabel = new Label("", labelStyle);
        recipeTitleLabel = new Label("", labelStyle);
        endLabel = new Label("", new Label.LabelStyle(font, new Color(0.9f, 0.75f, 0.45f, 1f)));

        Table hudTable = new Table();
        hudTable.top().left();
        hudTable.setFillParent(true);
        hudTable.add(hudLabel).pad(10f).left();
        hudTable.row();
        hudTable.add(tierLabel).padLeft(10f).left();

        Table leftPanel = new Table();
        leftPanel.top().left();
        leftPanel.setFillParent(true);
        leftPanel.add().expand().row();
        leftPanel.add(buildTable = new Table()).pad(10f).left().bottom();

        Table rightPanel = new Table();
        rightPanel.top().right();
        rightPanel.setFillParent(true);
        rightPanel.add(hqTable = new Table()).pad(10f).right().top();

        Table centerPanel = new Table();
        centerPanel.setFillParent(true);
        centerPanel.center();
        centerPanel.add(endLabel).pad(10f);

        recipeTable = new Table();
        recipeTable.top().right();
        recipeTable.setFillParent(true);
        recipeTable.add(recipeTitleLabel).pad(10f).right().row();
        recipeTable.add().expand().row();

        tooltipTable = new Table();
        tooltipTable.setBackground(new TextureRegionDrawable(new TextureRegion(tooltipBackground)));
        tooltipTable.pad(6f);
        tooltipTable.setVisible(false);

        uiStage.addActor(hudTable);
        uiStage.addActor(leftPanel);
        uiStage.addActor(rightPanel);
        uiStage.addActor(recipeTable);
        uiStage.addActor(centerPanel);
        uiStage.addActor(tooltipTable);

        rebuildBuildButtons();
        rebuildHqPanel();
        recipeTable.setVisible(false);
        endLabel.setVisible(false);
    }

    private void rebuildBuildButtons() {
        buildTable.clear();
        Label buildLabel = new Label("Construction", new Label.LabelStyle(font, new Color(0.75f, 0.82f, 0.86f, 1f)));
        buildTable.add(buildLabel).left().row();

        TextButton selectButton = new TextButton("Curseur", createButtonStyle());
        selectButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                toolMode = ToolMode.SELECT;
                selectedBuilding = null;
                recipeTable.setVisible(false);
            }
        });
        buildTable.add(selectButton).width(190f).height(36f).padTop(6f).left().row();

        removeToolButton = new TextButton("Supprimer", createButtonStyle());
        removeToolButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                toolMode = ToolMode.REMOVE;
                selectedBuilding = null;
                recipeTable.setVisible(false);
            }
        });
        buildTable.add(removeToolButton).width(190f).height(36f).padTop(6f).left().row();

        for (BuildingType type : BuildingType.values()) {
            if (type == BuildingType.HQ) continue;
            final TextButton button = new TextButton(type.label + " (" + getSizeLabel(type) + ")", createButtonStyle());
            button.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    toolMode = ToolMode.BUILD;
                    selectedType = type;
                }
            });
            buildTable.add(button).width(190f).height(36f).padTop(6f).left().row();
            button.setDisabled(type.unlockTier > getTier());
        }
    }

    private void rebuildRecipePanel(Building building) {
        recipeTable.clear();
        recipeTable.top().right();
        recipeTable.add(recipeTitleLabel).pad(10f).right().row();
        recipeTable.add().expand().row();

        if (building == null) {
            recipeTable.setVisible(false);
            return;
        }

        if (building instanceof ConstructorBuilding) {
            recipeTitleLabel.setText("Recettes constructeur");
            Table list = new Table();
            for (Recipe recipe : constructorRecipes) {
                if (recipe.unlockTier > getTier()) continue;
                TextButton button = new TextButton(recipe.label, createButtonStyle());
                button.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        building.setRecipe(recipe);
                    }
                });
                list.add(button).width(200f).height(34f).padTop(6f).row();
            }
            recipeTable.add(list).padRight(10f).right().row();
            recipeTable.setVisible(true);
            return;
        }

        if (building instanceof AssemblerBuilding) {
            recipeTitleLabel.setText("Recettes assembleur");
            Table list = new Table();
            for (Recipe recipe : assemblerRecipes) {
                if (recipe.unlockTier > getTier()) continue;
                TextButton button = new TextButton(recipe.label, createButtonStyle());
                button.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        building.setRecipe(recipe);
                    }
                });
                list.add(button).width(200f).height(34f).padTop(6f).row();
            }
            recipeTable.add(list).padRight(10f).right().row();
            recipeTable.setVisible(true);
            return;
        }

        if (building instanceof SmelterBuilding) {
            recipeTitleLabel.setText("Fonderie");
            Table list = new Table();
            TextButton button = new TextButton(smelterRecipe.label, createButtonStyle());
            button.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    building.setRecipe(smelterRecipe);
                }
            });
            list.add(button).width(200f).height(34f).padTop(6f).row();
            recipeTable.add(list).padRight(10f).right().row();
            recipeTable.setVisible(true);
            return;
        }

        if (building instanceof OutputFilterBuilding) {
            recipeTitleLabel.setText("Filtre sortie");
            OutputFilterBuilding filter = (OutputFilterBuilding) building;
            Table list = new Table();
            TextButton noneButton = new TextButton("Aucun", createButtonStyle());
            noneButton.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    filter.setFilterType(null);
                }
            });
            list.add(noneButton).width(200f).height(34f).padTop(6f).row();
            for (ResourceType type : ResourceType.values()) {
                TextButton button = new TextButton(type.label, createButtonStyle());
                button.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        filter.setFilterType(type);
                    }
                });
                list.add(button).width(200f).height(34f).padTop(6f).row();
            }
            recipeTable.add(list).padRight(10f).right().row();
            recipeTable.setVisible(true);
            return;
        }

        recipeTable.setVisible(false);
    }

    private void rebuildHqPanel() {
        hqTable.clear();
        Label hqLabel = new Label("QG", new Label.LabelStyle(font, new Color(0.75f, 0.82f, 0.86f, 1f)));
        hqTable.add(hqLabel).right().row();
        hqTable.add(inventoryLabel).right().padTop(6f).row();

        upgradeTier1Button = new TextButton("Palier 1", createButtonStyle());
        upgradeTier2Button = new TextButton("Palier 2", createButtonStyle());

        upgradeTier1Button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (getTier() == 0 && canAfford(tier1Cost)) {
                    payCost(tier1Cost);
                    setTier(1);
                }
            }
        });
        upgradeTier2Button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (getTier() == 1 && canAfford(tier2Cost)) {
                    payCost(tier2Cost);
                    setTier(2);
                }
            }
        });

        hqTable.add(upgradeTier1Button).right().width(130f).height(34f).padTop(10f).row();
        hqTable.add(upgradeTier2Button).right().width(130f).height(34f).padTop(6f).row();
    }

    private void updateHud() {
        String toolText = toolMode == ToolMode.BUILD ? "Construction" : toolMode == ToolMode.REMOVE ? "Suppression" : "Curseur";
        String selectionText = toolMode == ToolMode.BUILD ? selectedType.label : toolText;
        hudLabel.setText("Outil: " + selectionText + " | Dir: " + selectedDirection + " | LMB action | RMB retirer | R pivoter | WASD camera | zoom | Suppr: " + Input.Keys.toString(REMOVE_HOTKEY));
        tierLabel.setText("Palier " + getTier() + " | Tick: " + TICK_DURATION + "s");
    }

    private void updateInventoryPanel() {
        StringBuilder builder = new StringBuilder();
        builder.append("Stock QG\n");
        for (ResourceType type : ResourceType.values()) {
            int count = hq.output.get(type);
            builder.append(type.label).append(": ").append(count).append("\n");
        }
        inventoryLabel.setText(builder.toString());
    }

    private void updateUpgradeButtons() {
        upgradeTier1Button.setDisabled(getTier() != 0 || !canAfford(tier1Cost));
        upgradeTier2Button.setDisabled(getTier() != 1 || !canAfford(tier2Cost));
    }

    private void updateTooltip() {
        Vector2 world = screenToWorld(Gdx.input.getX(), Gdx.input.getY());
        int cellX = (int) (world.x / CELL_SIZE);
        int cellY = (int) (world.y / CELL_SIZE);
        if (!isInside(cellX, cellY)) {
            tooltipTable.setVisible(false);
            return;
        }

        tooltipTable.clear();
        boolean hasInfo = false;

        Tile tile = tiles[cellX][cellY];
        if (tile != null && tile.type != TileType.EMPTY) {
            addTooltipLine(tile.type.label, tile.type.color);
            hasInfo = true;
        }

        BeltCell belt = belts[cellX][cellY];
        if (belt != null) {
            addTooltipLine("Convoyeur: " + belt.direction, new Color(0.7f, 0.75f, 0.8f, 1f));
            hasInfo = true;
            if (belt.primary != null) {
                addTooltipLine("Item: " + belt.primary.resource.label, belt.primary.resource.color);
                hasInfo = true;
            }
            if (belt.secondary != null) {
                addTooltipLine("Item: " + belt.secondary.resource.label, belt.secondary.resource.color);
                hasInfo = true;
            }
        }

        Building building = buildingGrid[cellX][cellY];
        if (building != null) {
            addTooltipLine(building.type.label, new Color(0.9f, 0.9f, 0.95f, 1f));
            if (building instanceof ConstructorBuilding || building instanceof AssemblerBuilding || building instanceof SmelterBuilding) {
                Recipe current = building.getRecipe();
                addTooltipLine(current != null ? "Recette: " + current.label : "Recette: aucune", new Color(0.75f, 0.82f, 0.86f, 1f));
                addTooltipLine("Entree: " + building.input.getTotal() + " | Sortie: " + building.output.getTotal(), new Color(0.68f, 0.72f, 0.76f, 1f));
            }
            if (building instanceof ChestBuilding) {
                addTooltipLine("Stock: " + building.output.getTotal() + "/100", new Color(0.85f, 0.78f, 0.5f, 1f));
                for (ResourceType type : ResourceType.values()) {
                    int count = building.output.get(type);
                    if (count > 0) {
                        addTooltipLine(type.label + ": " + count, type.color);
                    }
                }
            }
            if (building instanceof HqBuilding) {
                addTooltipLine("Stock: infini", new Color(0.7f, 0.82f, 0.84f, 1f));
                for (ResourceType type : ResourceType.values()) {
                    int count = building.output.get(type);
                    if (count > 0) {
                        addTooltipLine(type.label + ": " + count, type.color);
                    }
                }
            }
            if (building instanceof OutputFilterBuilding) {
                OutputFilterBuilding filter = (OutputFilterBuilding) building;
                String label = filter.getFilterType() != null ? filter.getFilterType().label : "Aucun";
                addTooltipLine("Filtre: " + label, new Color(0.55f, 0.78f, 0.75f, 1f));
            }
            hasInfo = true;
        }

        if (!hasInfo) {
            tooltipTable.setVisible(false);
            return;
        }

        Vector2 stageCoords = uiStage.screenToStageCoordinates(new Vector2(Gdx.input.getX(), Gdx.input.getY()));
        tooltipTable.pack();
        float tooltipX = stageCoords.x + 18f;
        float tooltipY = stageCoords.y + 18f;
        tooltipTable.setPosition(tooltipX, tooltipY);
        tooltipTable.setVisible(true);
    }

    private void addTooltipLine(String text, Color color) {
        Label.LabelStyle style = new Label.LabelStyle(font, color);
        Label label = new Label(text, style);
        tooltipTable.add(label).left().row();
    }

    private void updateTick(float delta) {
        tickAccumulator += delta;
        while (tickAccumulator >= TICK_DURATION) {
            tickAccumulator -= TICK_DURATION;
            tick();
        }
    }

    private void tick() {
        for (Building building : buildings) {
            building.onTick(TICK_DURATION);
        }
        moveBelts();
        processOutputFilters();
        pushOutputsToBelts();
        checkWinCondition();
    }

    private void moveBelts() {
        BeltItem[][] nextPrimary = new BeltItem[MAP_WIDTH][MAP_HEIGHT];
        BeltItem[][] nextSecondary = new BeltItem[MAP_WIDTH][MAP_HEIGHT];

        for (int x = 0; x < MAP_WIDTH; x++) {
            for (int y = 0; y < MAP_HEIGHT; y++) {
                BeltCell cell = belts[x][y];
                if (cell == null) continue;
                processBeltItem(cell, cell.primary, nextPrimary, nextSecondary);
                processBeltItem(cell, cell.secondary, nextPrimary, nextSecondary);
            }
        }

        for (int x = 0; x < MAP_WIDTH; x++) {
            for (int y = 0; y < MAP_HEIGHT; y++) {
                BeltCell cell = belts[x][y];
                if (cell == null) continue;
                cell.primary = nextPrimary[x][y];
                cell.secondary = nextSecondary[x][y];
            }
        }
    }

    private void processBeltItem(BeltCell cell, BeltItem item, BeltItem[][] nextPrimary, BeltItem[][] nextSecondary) {
        if (item == null) return;
        Direction direction = cell.cross ? item.direction : cell.direction;
        int nx = cell.x + direction.dx;
        int ny = cell.y + direction.dy;

        if (!isInside(nx, ny)) {
            placeItem(cell.x, cell.y, item, nextPrimary, nextSecondary);
            return;
        }

        Building targetBuilding = buildingGrid[nx][ny];
        if (targetBuilding != null) {
            if (targetBuilding instanceof HqBuilding) {
                if (((HqBuilding) targetBuilding).store(item.resource)) return;
            } else if (targetBuilding instanceof ChestBuilding) {
                if (!isChestEntryAllowed((ChestBuilding) targetBuilding, cell.x, cell.y, direction)) {
                    placeItem(cell.x, cell.y, item, nextPrimary, nextSecondary);
                    return;
                }
                if (targetBuilding.accept(item.resource)) return;
            } else if (targetBuilding.canAccept(item.resource)) {
                if (targetBuilding.accept(item.resource)) return;
            }
            placeItem(cell.x, cell.y, item, nextPrimary, nextSecondary);
            return;
        }

        BeltCell targetBelt = belts[nx][ny];
        if (targetBelt != null) {
            BeltItem nextItem = new BeltItem(item.resource, targetBelt.cross ? item.direction : targetBelt.direction);
            if (targetBelt.canPlace(nextItem, nextPrimary[nx][ny], nextSecondary[nx][ny])) {
                placeItem(nx, ny, nextItem, nextPrimary, nextSecondary);
                return;
            }
        }

        placeItem(cell.x, cell.y, item, nextPrimary, nextSecondary);
    }

    private void placeItem(int x, int y, BeltItem item, BeltItem[][] nextPrimary, BeltItem[][] nextSecondary) {
        BeltCell belt = belts[x][y];
        if (belt == null) return;
        if (!belt.cross) {
            if (nextPrimary[x][y] == null) nextPrimary[x][y] = item;
            return;
        }
        if (nextPrimary[x][y] == null) {
            nextPrimary[x][y] = item;
            return;
        }
        if (nextSecondary[x][y] == null && nextPrimary[x][y].direction.isHorizontal() != item.direction.isHorizontal()) {
            nextSecondary[x][y] = item;
        }
    }

    private void pushOutputsToBelts() {
        for (Building building : buildings) {
            if (building instanceof HqBuilding || building instanceof ChestBuilding || building instanceof OutputFilterBuilding) {
                continue;
            }
            if (!building.hasOutput()) continue;
            ResourceType type = building.peekOutput();
            if (type == null) continue;
            Vector2 outputCell = findAdjacentBelt(building);
            if (outputCell == null) continue;
            BeltCell belt = belts[(int) outputCell.x][(int) outputCell.y];
            if (belt == null) continue;
            BeltItem item = new BeltItem(type, belt.direction);
            if (!belt.cross && belt.primary != null) continue;
            if (belt.cross) {
                if (belt.primary != null && belt.secondary != null) continue;
                if (belt.primary != null && belt.primary.direction.isHorizontal() == item.direction.isHorizontal()) continue;
                if (belt.secondary != null && belt.secondary.direction.isHorizontal() == item.direction.isHorizontal()) continue;
            }
            if (building.removeOutput(type)) {
                if (belt.cross) {
                    if (belt.primary == null) belt.primary = item;
                    else belt.secondary = item;
                } else {
                    belt.primary = item;
                }
            }
        }
    }

    private void processOutputFilters() {
        for (Building building : buildings) {
            if (!(building instanceof OutputFilterBuilding)) continue;
            OutputFilterBuilding filter = (OutputFilterBuilding) building;
            ResourceType filterType = filter.getFilterType();
            if (filterType == null) continue;

            StorageSource source = findAdjacentStorage(filter);
            if (source == null) continue;

            int outX = filter.x + source.outputDirection.dx;
            int outY = filter.y + source.outputDirection.dy;
            if (!isInside(outX, outY)) continue;
            BeltCell belt = belts[outX][outY];
            if (belt == null) continue;
            if (!canInsertOnBelt(belt, source.outputDirection)) continue;
            if (!extractFromStorage(source.building, filterType)) continue;

            insertOnBelt(belt, filterType, source.outputDirection);
        }
    }

    private StorageSource findAdjacentStorage(OutputFilterBuilding filter) {
        Direction[] dirs = new Direction[]{Direction.LEFT, Direction.RIGHT, Direction.DOWN, Direction.UP};
        for (Direction dir : dirs) {
            int sx = filter.x + dir.dx;
            int sy = filter.y + dir.dy;
            if (!isInside(sx, sy)) continue;
            Building source = buildingGrid[sx][sy];
            if (source instanceof HqBuilding || source instanceof ChestBuilding) {
                return new StorageSource(source, opposite(dir));
            }
        }
        return null;
    }

    private boolean extractFromStorage(Building source, ResourceType type) {
        if (source instanceof HqBuilding) {
            return ((HqBuilding) source).remove(type);
        }
        if (source instanceof ChestBuilding) {
            return ((ChestBuilding) source).remove(type);
        }
        return false;
    }

    private boolean canInsertOnBelt(BeltCell belt, Direction direction) {
        if (!belt.cross) {
            return belt.primary == null && belt.direction == direction;
        }
        if (belt.primary == null) return true;
        if (belt.secondary == null && belt.primary.direction.isHorizontal() != direction.isHorizontal()) return true;
        return false;
    }

    private void insertOnBelt(BeltCell belt, ResourceType type, Direction direction) {
        BeltItem item = new BeltItem(type, direction);
        if (!belt.cross) {
            belt.primary = item;
            return;
        }
        if (belt.primary == null) {
            belt.primary = item;
        } else {
            belt.secondary = item;
        }
    }

    private static class StorageSource {
        private final Building building;
        private final Direction outputDirection;

        private StorageSource(Building building, Direction outputDirection) {
            this.building = building;
            this.outputDirection = outputDirection;
        }
    }

    private Vector2 findAdjacentBelt(Building building) {
        Direction[] dirs = new Direction[]{Direction.RIGHT, Direction.UP, Direction.LEFT, Direction.DOWN};
        for (Direction dir : dirs) {
            int cx = building.x + (dir == Direction.RIGHT ? building.width : dir == Direction.LEFT ? -1 : 0);
            int cy = building.y + (dir == Direction.UP ? building.height : dir == Direction.DOWN ? -1 : 0);
            if (dir == Direction.RIGHT || dir == Direction.LEFT) {
                for (int y = building.y; y < building.y + building.height; y++) {
                    int x = cx;
                    if (isInside(x, y) && belts[x][y] != null) return new Vector2(x, y);
                }
            } else {
                for (int x = building.x; x < building.x + building.width; x++) {
                    int y = cy;
                    if (isInside(x, y) && belts[x][y] != null) return new Vector2(x, y);
                }
            }
        }
        return null;
    }

    private void checkWinCondition() {
        if (hq.output.get(ResourceType.ADVANCED_PART) > 0) {
            endLabel.setText("Demo terminee - Piece avancee livree au QG");
            endLabel.setVisible(true);
        }
    }

    private void renderTiles() {
        for (int x = 0; x < MAP_WIDTH; x++) {
            for (int y = 0; y < MAP_HEIGHT; y++) {
                shapeRenderer.setColor(tiles[x][y].type.color);
                shapeRenderer.rect(x * CELL_SIZE, y * CELL_SIZE, CELL_SIZE, CELL_SIZE);
            }
        }
    }

    private void renderBelts() {
        for (int x = 0; x < MAP_WIDTH; x++) {
            for (int y = 0; y < MAP_HEIGHT; y++) {
                BeltCell cell = belts[x][y];
                if (cell == null) continue;
                shapeRenderer.setColor(cell.cross ? new Color(0.62f, 0.55f, 0.38f, 1f) : new Color(0.3f, 0.34f, 0.38f, 1f));
                shapeRenderer.rect(x * CELL_SIZE + 6, y * CELL_SIZE + 6, CELL_SIZE - 12, CELL_SIZE - 12);
            }
        }
    }

    private void renderBuildingIoMarkers() {
        Color inputColor = new Color(0.4f, 0.78f, 0.45f, 1f);
        Color outputColor = new Color(0.9f, 0.6f, 0.3f, 1f);
        Color neutralColor = new Color(0.65f, 0.7f, 0.9f, 1f);
        float markerSize = 6f;
        float inset = 2f;

        for (Building building : buildings) {
            if (building instanceof OutputFilterBuilding) {
                StorageSource source = findAdjacentStorage((OutputFilterBuilding) building);
                if (source != null) {
                    float filterMarkerSize = 8f;
                    float centerX = building.x * CELL_SIZE + CELL_SIZE / 2f - filterMarkerSize / 2f;
                    float centerY = building.y * CELL_SIZE + CELL_SIZE / 2f - filterMarkerSize / 2f;
                    float shift = CELL_SIZE * 0.35f;
                    float dx = source.outputDirection.dx * shift;
                    float dy = source.outputDirection.dy * shift;
                    shapeRenderer.setColor(outputColor);
                    shapeRenderer.rect(centerX + dx, centerY + dy, filterMarkerSize, filterMarkerSize);
                }
            }

            if (building instanceof ChestBuilding) {
                shapeRenderer.setColor(neutralColor);
                if (building.direction.isHorizontal()) {
                    float leftX = building.x * CELL_SIZE + inset;
                    float rightX = (building.x + building.width) * CELL_SIZE - markerSize - inset;
                    float centerY = building.y * CELL_SIZE + (building.height * CELL_SIZE - markerSize) / 2f;
                    shapeRenderer.rect(leftX, centerY, markerSize, markerSize);
                    shapeRenderer.rect(rightX, centerY, markerSize, markerSize);
                } else {
                    float bottomY = building.y * CELL_SIZE + inset;
                    float topY = (building.y + building.height) * CELL_SIZE - markerSize - inset;
                    float centerX = building.x * CELL_SIZE + (building.width * CELL_SIZE - markerSize) / 2f;
                    shapeRenderer.rect(centerX, bottomY, markerSize, markerSize);
                    shapeRenderer.rect(centerX, topY, markerSize, markerSize);
                }
            }

            int startX = building.x;
            int startY = building.y;
            int endX = building.x + building.width - 1;
            int endY = building.y + building.height - 1;

            for (int y = startY; y <= endY; y++) {
                int beltX = startX - 1;
                if (isInside(beltX, y) && belts[beltX][y] != null) {
                    BeltCell belt = belts[beltX][y];
                    Color color = resolveIoColor(belt, Direction.RIGHT, inputColor, outputColor, neutralColor);
                    shapeRenderer.setColor(color);
                    shapeRenderer.rect(startX * CELL_SIZE + inset, y * CELL_SIZE + (CELL_SIZE - markerSize) / 2f, markerSize, markerSize);
                }
                beltX = endX + 1;
                if (isInside(beltX, y) && belts[beltX][y] != null) {
                    BeltCell belt = belts[beltX][y];
                    Color color = resolveIoColor(belt, Direction.LEFT, inputColor, outputColor, neutralColor);
                    shapeRenderer.setColor(color);
                    shapeRenderer.rect((endX + 1) * CELL_SIZE - markerSize - inset, y * CELL_SIZE + (CELL_SIZE - markerSize) / 2f, markerSize, markerSize);
                }
            }

            for (int x = startX; x <= endX; x++) {
                int beltY = startY - 1;
                if (isInside(x, beltY) && belts[x][beltY] != null) {
                    BeltCell belt = belts[x][beltY];
                    Color color = resolveIoColor(belt, Direction.UP, inputColor, outputColor, neutralColor);
                    shapeRenderer.setColor(color);
                    shapeRenderer.rect(x * CELL_SIZE + (CELL_SIZE - markerSize) / 2f, startY * CELL_SIZE + inset, markerSize, markerSize);
                }
                beltY = endY + 1;
                if (isInside(x, beltY) && belts[x][beltY] != null) {
                    BeltCell belt = belts[x][beltY];
                    Color color = resolveIoColor(belt, Direction.DOWN, inputColor, outputColor, neutralColor);
                    shapeRenderer.setColor(color);
                    shapeRenderer.rect(x * CELL_SIZE + (CELL_SIZE - markerSize) / 2f, (endY + 1) * CELL_SIZE - markerSize - inset, markerSize, markerSize);
                }
            }
        }
    }

    private Color resolveIoColor(BeltCell belt, Direction directionToBuilding, Color inputColor, Color outputColor, Color neutralColor) {
        if (belt.cross) return neutralColor;
        if (belt.direction == directionToBuilding) return inputColor;
        if (belt.direction == opposite(directionToBuilding)) return outputColor;
        return neutralColor;
    }

    private void renderBeltDirections() {
        shapeRenderer.setColor(Color.WHITE);
        for (int x = 0; x < MAP_WIDTH; x++) {
            for (int y = 0; y < MAP_HEIGHT; y++) {
                BeltCell cell = belts[x][y];
                if (cell == null) continue;
                drawArrow(x * CELL_SIZE, y * CELL_SIZE, cell.direction);
                if (cell.cross) {
                    Direction secondary = cell.direction.isHorizontal() ? Direction.UP : Direction.RIGHT;
                    drawArrow(x * CELL_SIZE, y * CELL_SIZE, secondary);
                }
            }
        }
    }

    private void renderBeltItems() {
        for (int x = 0; x < MAP_WIDTH; x++) {
            for (int y = 0; y < MAP_HEIGHT; y++) {
                BeltCell cell = belts[x][y];
                if (cell == null) continue;
                renderBeltItem(cell.primary, x, y, 0);
                renderBeltItem(cell.secondary, x, y, 1);
            }
        }
    }

    private void renderBeltItem(BeltItem item, int x, int y, int offsetIndex) {
        if (item == null) return;
        shapeRenderer.setColor(item.resource.color);
        float size = CELL_SIZE * 0.35f;
        float offset = offsetIndex == 0 ? 6f : 18f;
        shapeRenderer.rect(x * CELL_SIZE + offset, y * CELL_SIZE + offset, size, size);
    }

    private void renderBuildings() {
        for (Building building : buildings) {
            shapeRenderer.setColor(building.type.color);
            shapeRenderer.rect(building.x * CELL_SIZE, building.y * CELL_SIZE,
                building.width * CELL_SIZE, building.height * CELL_SIZE);
        }
    }

    private void renderSelection() {
        if (selectedBuilding == null) return;
        shapeRenderer.setColor(new Color(0.9f, 0.9f, 0.6f, 0.25f));
        shapeRenderer.rect(selectedBuilding.x * CELL_SIZE, selectedBuilding.y * CELL_SIZE,
            selectedBuilding.width * CELL_SIZE, selectedBuilding.height * CELL_SIZE);
    }

    private void renderGhost() {
        if (toolMode != ToolMode.BUILD) return;
        Vector2 world = screenToWorld(Gdx.input.getX(), Gdx.input.getY());
        int cellX = (int) (world.x / CELL_SIZE);
        int cellY = (int) (world.y / CELL_SIZE);
        if (!isInside(cellX, cellY)) return;
        boolean canPlace = canPlace(cellX, cellY, selectedType);
        Color color = canPlace ? new Color(0.35f, 0.6f, 0.4f, 0.35f) : new Color(0.7f, 0.25f, 0.25f, 0.35f);
        shapeRenderer.setColor(color);
        shapeRenderer.rect(cellX * CELL_SIZE, cellY * CELL_SIZE,
            getFootprintWidth(selectedType, selectedDirection) * CELL_SIZE,
            getFootprintHeight(selectedType, selectedDirection) * CELL_SIZE);
    }

    private void renderGrid() {
        shapeRenderer.setColor(new Color(0.13f, 0.16f, 0.19f, 1f));
        for (int x = 0; x <= MAP_WIDTH; x++) {
            float worldX = x * CELL_SIZE;
            shapeRenderer.line(worldX, 0, worldX, MAP_HEIGHT * CELL_SIZE);
        }
        for (int y = 0; y <= MAP_HEIGHT; y++) {
            float worldY = y * CELL_SIZE;
            shapeRenderer.line(0, worldY, MAP_WIDTH * CELL_SIZE, worldY);
        }
    }

    private void drawArrow(float x, float y, Direction dir) {
        float center = CELL_SIZE / 2f;
        float length = CELL_SIZE * 0.3f;
        float cx = x + center;
        float cy = y + center;

        float ex = cx + dir.dx * length;
        float ey = cy + dir.dy * length;
        float hx = cx - dir.dx * length * 0.6f;
        float hy = cy - dir.dy * length * 0.6f;
        shapeRenderer.line(hx, hy, ex, ey);

        float wing = CELL_SIZE * 0.12f;
        if (dir == Direction.UP || dir == Direction.DOWN) {
            shapeRenderer.line(ex, ey, ex - wing, ey - dir.dy * wing);
            shapeRenderer.line(ex, ey, ex + wing, ey - dir.dy * wing);
        } else {
            shapeRenderer.line(ex, ey, ex - dir.dx * wing, ey - wing);
            shapeRenderer.line(ex, ey, ex - dir.dx * wing, ey + wing);
        }
    }

    private Direction opposite(Direction direction) {
        switch (direction) {
            case UP:
                return Direction.DOWN;
            case DOWN:
                return Direction.UP;
            case LEFT:
                return Direction.RIGHT;
            case RIGHT:
                return Direction.LEFT;
            default:
                return Direction.RIGHT;
        }
    }

    private void updateCamera(float delta) {
        float speed = 420f * delta;
        if (Gdx.input.isKeyPressed(Input.Keys.A)) camera.position.x -= speed;
        if (Gdx.input.isKeyPressed(Input.Keys.D)) camera.position.x += speed;
        if (Gdx.input.isKeyPressed(Input.Keys.W)) camera.position.y += speed;
        if (Gdx.input.isKeyPressed(Input.Keys.S)) camera.position.y -= speed;

        float maxX = MAP_WIDTH * CELL_SIZE;
        float maxY = MAP_HEIGHT * CELL_SIZE;
        camera.position.x = clamp(camera.position.x, 0, maxX);
        camera.position.y = clamp(camera.position.y, 0, maxY);
        camera.update();
    }

    private Vector2 screenToWorld(int screenX, int screenY) {
        Vector2 world = new Vector2(screenX, screenY);
        worldViewport.unproject(world);
        return world;
    }

    private float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private boolean isInside(int cellX, int cellY) {
        return cellX >= 0 && cellY >= 0 && cellX < MAP_WIDTH && cellY < MAP_HEIGHT;
    }

    private boolean canPlace(int cellX, int cellY, BuildingType type) {
        if (!isInside(cellX, cellY)) return false;
        int width = getFootprintWidth(type, selectedDirection);
        int height = getFootprintHeight(type, selectedDirection);
        if (cellX + width > MAP_WIDTH || cellY + height > MAP_HEIGHT) return false;

        if (type == BuildingType.BELT || type == BuildingType.BELT_CROSS) {
            if (tiles[cellX][cellY].type != TileType.EMPTY) return false;
            if (buildingGrid[cellX][cellY] != null) return false;
            if (belts[cellX][cellY] != null) return false;
            return type.unlockTier <= getTier();
        }

        if (type == BuildingType.OUTPUT_FILTER) {
            if (tiles[cellX][cellY].type != TileType.EMPTY) return false;
            if (buildingGrid[cellX][cellY] != null) return false;
            if (belts[cellX][cellY] != null) return false;
            return isOutputFilterPlacementAllowed(cellX, cellY);
        }

        for (int x = cellX; x < cellX + width; x++) {
            for (int y = cellY; y < cellY + height; y++) {
                if (buildingGrid[x][y] != null) return false;
                if (belts[x][y] != null) return false;
            }
        }

        if (type == BuildingType.MINE) {
            TileType deposit = tiles[cellX][cellY].type;
            if (deposit != TileType.IRON_DEPOSIT && deposit != TileType.COPPER_DEPOSIT && deposit != TileType.GOLD_DEPOSIT) return false;
            for (int x = cellX; x < cellX + width; x++) {
                for (int y = cellY; y < cellY + height; y++) {
                    if (tiles[x][y].type != deposit) return false;
                }
            }
            return true;
        }

        for (int x = cellX; x < cellX + width; x++) {
            for (int y = cellY; y < cellY + height; y++) {
                if (tiles[x][y].type != TileType.EMPTY) return false;
            }
        }
        return type.unlockTier <= getTier();
    }

    private boolean isOutputFilterPlacementAllowed(int cellX, int cellY) {
        if (hq == null) return false;
        int left = hq.x - 1;
        int right = hq.x + hq.width;
        int bottom = hq.y - 1;
        int top = hq.y + hq.height;

        if (cellX == left && cellY >= hq.y && cellY < hq.y + hq.height) return true;
        if (cellX == right && cellY >= hq.y && cellY < hq.y + hq.height) return true;
        if (cellY == bottom && cellX >= hq.x && cellX < hq.x + hq.width) return true;
        if (cellY == top && cellX >= hq.x && cellX < hq.x + hq.width) return true;
        return false;
    }

    private void placeBuilding(int cellX, int cellY, BuildingType type) {
        if (!canPlace(cellX, cellY, type)) return;
        if (type == BuildingType.BELT || type == BuildingType.BELT_CROSS) {
            belts[cellX][cellY] = new BeltCell(cellX, cellY, selectedDirection, type == BuildingType.BELT_CROSS);
            return;
        }

        if (type == BuildingType.OUTPUT_FILTER) {
            OutputFilterBuilding filter = new OutputFilterBuilding(cellX, cellY, selectedDirection);
            buildings.add(filter);
            buildingGrid[cellX][cellY] = filter;
            return;
        }

        Building building = null;
        if (type == BuildingType.MINE) {
            TileType deposit = tiles[cellX][cellY].type;
            ResourceType ore = deposit == TileType.IRON_DEPOSIT ? ResourceType.IRON_ORE :
                deposit == TileType.COPPER_DEPOSIT ? ResourceType.COPPER_ORE : ResourceType.GOLD_ORE;
            building = new MineBuilding(cellX, cellY, selectedDirection, ore, 1.0f);
        } else if (type == BuildingType.FOUNDRY) {
            building = new SmelterBuilding(cellX, cellY, selectedDirection, smelterRecipe);
        } else if (type == BuildingType.CONSTRUCTOR) {
            ConstructorBuilding constructor = new ConstructorBuilding(cellX, cellY, selectedDirection);
            constructor.setRecipe(firstUnlockedRecipe(constructorRecipes));
            building = constructor;
        } else if (type == BuildingType.ASSEMBLER) {
            AssemblerBuilding assembler = new AssemblerBuilding(cellX, cellY, selectedDirection);
            assembler.setRecipe(firstUnlockedRecipe(assemblerRecipes));
            building = assembler;
        } else if (type == BuildingType.CHEST) {
            building = new ChestBuilding(cellX, cellY, selectedDirection);
        }

        if (building == null) return;
        buildings.add(building);
        for (int x = cellX; x < cellX + building.width; x++) {
            for (int y = cellY; y < cellY + building.height; y++) {
                buildingGrid[x][y] = building;
            }
        }
    }

    private void placeHq(int cellX, int cellY) {
        hq = new HqBuilding(cellX, cellY);
        buildings.add(hq);
        for (int x = cellX; x < cellX + hq.width; x++) {
            for (int y = cellY; y < cellY + hq.height; y++) {
                buildingGrid[x][y] = hq;
            }
        }
    }

    private void removeAt(int cellX, int cellY) {
        if (!isInside(cellX, cellY)) return;
        BeltCell belt = belts[cellX][cellY];
        if (belt != null) {
            belts[cellX][cellY] = null;
            return;
        }

        Building building = buildingGrid[cellX][cellY];
        if (building == null) return;
        if (building instanceof HqBuilding) return;
        buildings.removeValue(building, true);
        for (int x = building.x; x < building.x + building.width; x++) {
            for (int y = building.y; y < building.y + building.height; y++) {
                buildingGrid[x][y] = null;
            }
        }
    }

    private void fillDeposit(int startX, int startY, int width, int height, TileType type) {
        for (int x = startX; x < startX + width; x++) {
            for (int y = startY; y < startY + height; y++) {
                if (isInside(x, y)) tiles[x][y].type = type;
            }
        }
    }

    private Recipe firstUnlockedRecipe(List<Recipe> recipes) {
        for (Recipe recipe : recipes) {
            if (recipe.unlockTier <= getTier()) return recipe;
        }
        return null;
    }

    private void unlockGoldZone() {
        for (int x = 28; x < 34; x++) {
            for (int y = 28; y < 34; y++) {
                if (isInside(x, y) && tiles[x][y].type == TileType.BLOCKED) tiles[x][y].type = TileType.GOLD_DEPOSIT;
            }
        }
    }

    private int getTier() {
        return hq != null ? hq.getTier() : 0;
    }

    private void setTier(int tier) {
        hq.setTier(tier);
        if (tier >= 1) unlockGoldZone();
        rebuildBuildButtons();
        if (selectedBuilding != null) rebuildRecipePanel(selectedBuilding);
    }

    private boolean canAfford(Map<ResourceType, Integer> cost) {
        for (Map.Entry<ResourceType, Integer> entry : cost.entrySet()) {
            if (hq.output.get(entry.getKey()) < entry.getValue()) return false;
        }
        return true;
    }

    private void payCost(Map<ResourceType, Integer> cost) {
        for (Map.Entry<ResourceType, Integer> entry : cost.entrySet()) {
            hq.output.remove(entry.getKey(), entry.getValue());
        }
    }

    private Map<ResourceType, Integer> mapOf(ResourceType a, int aCount) {
        Map<ResourceType, Integer> map = new EnumMap<>(ResourceType.class);
        map.put(a, aCount);
        return map;
    }

    private Map<ResourceType, Integer> mapOf(ResourceType a, int aCount, ResourceType b, int bCount) {
        Map<ResourceType, Integer> map = new EnumMap<>(ResourceType.class);
        map.put(a, aCount);
        map.put(b, bCount);
        return map;
    }

    private int getFootprintWidth(BuildingType type, Direction direction) {
        if (type == BuildingType.CHEST) return direction.isHorizontal() ? 2 : 1;
        return type.size;
    }

    private int getFootprintHeight(BuildingType type, Direction direction) {
        if (type == BuildingType.CHEST) return direction.isHorizontal() ? 1 : 2;
        return type.size;
    }

    private String getSizeLabel(BuildingType type) {
        if (type == BuildingType.CHEST) return "2x1";
        return type.size + "x" + type.size;
    }

    private boolean isChestEntryAllowed(ChestBuilding chest, int beltX, int beltY, Direction moveDirection) {
        if (chest.direction.isHorizontal()) {
            if (beltX == chest.x - 1 && beltY >= chest.y && beltY < chest.y + chest.height) {
                return moveDirection == Direction.RIGHT;
            }
            if (beltX == chest.x + chest.width && beltY >= chest.y && beltY < chest.y + chest.height) {
                return moveDirection == Direction.LEFT;
            }
            return false;
        }

        if (beltY == chest.y - 1 && beltX >= chest.x && beltX < chest.x + chest.width) {
            return moveDirection == Direction.UP;
        }
        if (beltY == chest.y + chest.height && beltX >= chest.x && beltX < chest.x + chest.width) {
            return moveDirection == Direction.DOWN;
        }
        return false;
    }

    private TextButton.TextButtonStyle createButtonStyle() {
        TextButton.TextButtonStyle style = new TextButton.TextButtonStyle();
        style.font = font;
        style.fontColor = Color.WHITE;
        style.up = new TextureRegionDrawable(new TextureRegion(buttonUp));
        style.over = new TextureRegionDrawable(new TextureRegion(buttonOver));
        style.down = new TextureRegionDrawable(new TextureRegion(buttonDown));
        return style;
    }

    private Texture createTexture(Color color) {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(color);
        pixmap.fill();
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        return texture;
    }

    private class GameInput extends InputAdapter {
        @Override
        public boolean touchDown(int screenX, int screenY, int pointer, int button) {
            Vector2 world = screenToWorld(screenX, screenY);
            int cellX = (int) (world.x / CELL_SIZE);
            int cellY = (int) (world.y / CELL_SIZE);
            if (!isInside(cellX, cellY)) return false;

            if (button == Input.Buttons.LEFT) {
                Building building = buildingGrid[cellX][cellY];
                if (building != null && !Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT)) {
                    selectedBuilding = building;
                    rebuildRecipePanel(building);
                    toolMode = ToolMode.SELECT;
                    return true;
                }
                if (toolMode == ToolMode.REMOVE) {
                    removeAt(cellX, cellY);
                    return true;
                }
                if (toolMode == ToolMode.SELECT) {
                    selectedBuilding = null;
                    recipeTable.setVisible(false);
                    return true;
                }
                placeBuilding(cellX, cellY, selectedType);
                return true;
            }
            if (button == Input.Buttons.RIGHT) {
                removeAt(cellX, cellY);
                return true;
            }
            return false;
        }

        @Override
        public boolean keyDown(int keycode) {
            if (keycode == Input.Keys.NUM_1) {
                toolMode = ToolMode.BUILD;
                selectedType = BuildingType.MINE;
            }
            if (keycode == Input.Keys.NUM_2) {
                toolMode = ToolMode.BUILD;
                selectedType = BuildingType.CONSTRUCTOR;
            }
            if (keycode == Input.Keys.NUM_3) {
                toolMode = ToolMode.BUILD;
                selectedType = BuildingType.FOUNDRY;
            }
            if (keycode == Input.Keys.NUM_4) {
                toolMode = ToolMode.BUILD;
                selectedType = BuildingType.ASSEMBLER;
            }
            if (keycode == Input.Keys.NUM_5) {
                toolMode = ToolMode.BUILD;
                selectedType = BuildingType.BELT;
            }
            if (keycode == Input.Keys.NUM_6) {
                toolMode = ToolMode.BUILD;
                selectedType = BuildingType.BELT_CROSS;
            }
            if (keycode == Input.Keys.NUM_7) {
                toolMode = ToolMode.BUILD;
                selectedType = BuildingType.CHEST;
            }
            if (keycode == Input.Keys.NUM_8) {
                toolMode = ToolMode.BUILD;
                selectedType = BuildingType.OUTPUT_FILTER;
            }
            if (keycode == Input.Keys.R) selectedDirection = selectedDirection.next();
            if (keycode == REMOVE_HOTKEY) {
                toolMode = ToolMode.REMOVE;
                selectedBuilding = null;
                recipeTable.setVisible(false);
            }
            if (keycode == Input.Keys.ESCAPE) {
                toolMode = ToolMode.SELECT;
                selectedBuilding = null;
                recipeTable.setVisible(false);
            }
            return false;
        }

        @Override
        public boolean scrolled(float amountX, float amountY) {
            float zoom = camera.zoom + amountY * 0.05f;
            camera.zoom = clamp(zoom, 0.4f, 2.2f);
            camera.update();
            return true;
        }
    }
}
