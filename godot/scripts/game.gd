extends Node2D

const GRAVITY := 1050.0
const BIRD_RADIUS := 24.0
const SLING := Vector2(205, 485)
const MAX_DRAG := 145.0
const LEVELS := [
	[Vector2(790, 545), Vector2(850, 545), Vector2(820, 465)],
	[Vector2(760, 545), Vector2(820, 545), Vector2(880, 545), Vector2(790, 455), Vector2(850, 455), Vector2(820, 365)],
	[Vector2(755, 545), Vector2(815, 545), Vector2(875, 545), Vector2(935, 545), Vector2(785, 455), Vector2(845, 455), Vector2(905, 455), Vector2(815, 365), Vector2(875, 365)]
]

var bird: RigidBody2D
var dragging := false
var launched := false
var level_index := 0
var score := 0
var shots := 0
var blocks: Array[RigidBody2D] = []
var pigs: Array[RigidBody2D] = []
var message := "اسحب الطائر إلى الخلف ثم أفلته"

func _ready() -> void:
	_create_ground()
	_build_level()
	set_process(true)

func _create_ground() -> void:
	var ground := StaticBody2D.new()
	ground.position = Vector2(640, 590)
	var shape := RectangleShape2D.new()
	shape.size = Vector2(1600, 40)
	var collision := CollisionShape2D.new()
	collision.shape = shape
	ground.add_child(collision)
	add_child(ground)

func _physics_process(_delta: float) -> void:
	if launched and bird and bird.sleeping:
		_check_level_end()
	queue_redraw()

func _input(event: InputEvent) -> void:
	if event is InputEventScreenTouch:
		if event.pressed:
			_begin_drag(event.position)
		else:
			_release_bird()
	elif event is InputEventScreenDrag and dragging:
		_drag_to(event.position)
	elif event is InputEventMouseButton:
		if event.button_index == MOUSE_BUTTON_LEFT:
			if event.pressed:
				_begin_drag(event.position)
			else:
				_release_bird()
	elif event is InputEventMouseMotion and dragging:
		_drag_to(event.position)

func _begin_drag(pos: Vector2) -> void:
	if launched or bird == null:
		return
	if pos.distance_to(bird.global_position) < 70.0:
		dragging = true
		bird.freeze = true
		_drag_to(pos)

func _drag_to(pos: Vector2) -> void:
	var offset := pos - SLING
	if offset.length() > MAX_DRAG:
		offset = offset.normalized() * MAX_DRAG
	bird.global_position = SLING + offset
	queue_redraw()

func _release_bird() -> void:
	if not dragging or bird == null:
		return
	dragging = false
	var pull := SLING - bird.global_position
	if pull.length() < 12.0:
		bird.global_position = SLING
		bird.freeze = false
		return
	shots += 1
	bird.freeze = false
	bird.sleeping = false
	bird.linear_velocity = pull * 5.2
	launched = true
	message = "أصب الهدف وحطّم البرج!"

func _build_level() -> void:
	for body in blocks + pigs:
		if is_instance_valid(body):
			body.queue_free()
	blocks.clear()
	pigs.clear()
	if bird and is_instance_valid(bird):
		bird.queue_free()
	_create_bird()
	var layout: Array = LEVELS[level_index % LEVELS.size()]
	for i in range(layout.size()):
		var pos: Vector2 = layout[i]
		_create_block(pos, i % 3 == 0)
	_create_pig(Vector2(820 + (level_index % 3) * 18, 510))
	if level_index > 0:
		_create_pig(Vector2(870, 510))
	launched = false
	message = "اسحب الطائر إلى الخلف ثم أفلته"
	queue_redraw()

func _create_bird() -> void:
	bird = RigidBody2D.new()
	bird.name = "Bird"
	bird.global_position = SLING
	bird.mass = 1.2
	bird.gravity_scale = 1.0
	bird.freeze = true
	bird.continuous_cd = RigidBody2D.CCD_MODE_CAST_RAY
	bird.contact_monitor = true
	bird.max_contacts_reported = 8
	bird.body_entered.connect(_on_bird_body_entered)
	var shape := CircleShape2D.new()
	shape.radius = BIRD_RADIUS
	var collision := CollisionShape2D.new()
	collision.shape = shape
	bird.add_child(collision)
	add_child(bird)

func _create_block(pos: Vector2, stone: bool) -> void:
	var body := RigidBody2D.new()
	body.global_position = pos
	body.mass = 2.8 if stone else 1.0
	body.set_meta("stone", stone)
	var shape := RectangleShape2D.new()
	shape.size = Vector2(28, 118) if pos.y < 500 else Vector2(58, 28)
	var collision := CollisionShape2D.new()
	collision.shape = shape
	body.add_child(collision)
	add_child(body)
	blocks.append(body)

func _create_pig(pos: Vector2) -> void:
	var body := RigidBody2D.new()
	body.global_position = pos
	body.mass = 0.65
	var shape := CircleShape2D.new()
	shape.radius = 25.0
	var collision := CollisionShape2D.new()
	collision.shape = shape
	body.add_child(collision)
	add_child(body)
	pigs.append(body)

func _on_bird_body_entered(body: Node) -> void:
	if body in pigs and bird and bird.linear_velocity.length() > 150.0:
		body.queue_free()
		score += 500
	elif body in blocks and bird and bird.linear_velocity.length() > 260.0:
		var impulse := bird.linear_velocity.normalized() * minf(bird.linear_velocity.length() * 0.55, 650.0)
		body.apply_central_impulse(impulse)

func _check_level_end() -> void:
	var alive := 0
	for pig in pigs:
		if is_instance_valid(pig) and pig.global_position.y < 760:
			alive += 1
	if alive == 0:
		score += 1000
		message = "ممتاز! اضغط للانتقال إلى المرحلة التالية"
	elif bird.global_position.x > 1320 or bird.global_position.y > 780:
		message = "انتهت المحاولة — اضغط لإعادة المرحلة"

func _unhandled_input(event: InputEvent) -> void:
	if event is InputEventScreenTouch and event.pressed:
		_handle_restart_tap(event.position)
	elif event is InputEventMouseButton and event.pressed and event.button_index == MOUSE_BUTTON_LEFT:
		_handle_restart_tap(event.position)

func _handle_restart_tap(pos: Vector2) -> void:
	if dragging:
		return
	if message.begins_with("ممتاز"):
		level_index += 1
		_build_level()
	elif message.begins_with("انتهت"):
		_build_level()

func _draw() -> void:
	var screen := get_viewport_rect().size
	draw_rect(Rect2(Vector2.ZERO, screen), Color("#82d7fa"))
	draw_circle(Vector2(1080, 105), 54, Color("#fff0a8"))
	for i in range(7):
		var x := float(i) * 220.0 - 20.0
		draw_colored_polygon(PackedVector2Array([Vector2(x, 520), Vector2(x + 130, 280 + (i % 3) * 45), Vector2(x + 270, 520)]), Color("#86bd8b"))
	draw_rect(Rect2(0, 570, screen.x, 150), Color("#78c94e"))
	draw_rect(Rect2(0, 570, screen.x, 12), Color("#4d9b3b"))
	_draw_slingshot()
	for body in blocks:
		if is_instance_valid(body):
			_draw_block(body)
	for pig in pigs:
		if is_instance_valid(pig) and pig.global_position.y < 760:
			_draw_pig(pig.global_position)
	if bird and is_instance_valid(bird):
		draw_circle(bird.global_position + Vector2(3, 5), BIRD_RADIUS + 2, Color("#8c2530"))
		draw_circle(bird.global_position, BIRD_RADIUS, Color("#ed3945"))
		draw_circle(bird.global_position + Vector2(-7, -7), 7, Color("#ff9a88"))
		draw_circle(bird.global_position + Vector2(7, -2), 7, Color.WHITE)
		draw_circle(bird.global_position + Vector2(9, -1), 3.5, Color("#222b38"))
	draw_rect(Rect2(20, 18, 530, 58), Color(0.04, 0.13, 0.22, 0.68), true, 14)
	draw_string(ThemeDB.fallback_font, Vector2(40, 55), "FEATHER FRENZY   •   المرحلة %d   •   النقاط %d" % [level_index + 1, score], HORIZONTAL_ALIGNMENT_LEFT, -1, 25, Color.WHITE)
	draw_string(ThemeDB.fallback_font, Vector2(30, 690), message, HORIZONTAL_ALIGNMENT_LEFT, -1, 23, Color("#17364a"))

func _draw_slingshot() -> void:
	draw_line(Vector2(175, 590), Vector2(188, 455), Color("#70401f"), 18)
	draw_line(Vector2(235, 590), Vector2(220, 455), Color("#70401f"), 18)
	if dragging and bird:
		draw_line(Vector2(188, 458), bird.global_position, Color("#4a2a19"), 7)
		draw_line(Vector2(220, 458), bird.global_position, Color("#4a2a19"), 7)
	else:
		draw_line(Vector2(188, 458), SLING, Color("#4a2a19"), 7)
		draw_line(Vector2(220, 458), SLING, Color("#4a2a19"), 7)

func _draw_block(body: RigidBody2D) -> void:
	var stone: bool = body.get_meta("stone", false)
	var size := Vector2(28, 118) if body.position.y < 500 else Vector2(58, 28)
	var color := Color("#9ba8b4") if stone else Color("#c78343")
	var rect := Rect2(-size * 0.5, size)
	draw_set_transform(body.global_position, body.global_rotation)
	draw_rect(rect, color)
	draw_rect(rect, Color("#593a28"), false, 4)
	draw_line(rect.position + Vector2(4, 8), rect.position + Vector2(size.x - 4, 8), Color(1, 1, 1, 0.24), 3)
	draw_set_transform(Vector2.ZERO)

func _draw_pig(pos: Vector2) -> void:
	draw_circle(pos + Vector2(2, 4), 26, Color("#397e28"))
	draw_circle(pos, 25, Color("#83d83d"))
	draw_circle(pos + Vector2(-9, -7), 7, Color.WHITE)
	draw_circle(pos + Vector2(9, -7), 7, Color.WHITE)
	draw_circle(pos + Vector2(-8, -6), 3, Color("#1d2b20"))
	draw_circle(pos + Vector2(10, -6), 3, Color("#1d2b20"))
	draw_colored_polygon(PackedVector2Array([pos + Vector2(-13, 4), pos + Vector2(13, 4), pos + Vector2(10, 15), pos + Vector2(-10, 15)]), Color("#5ca92c"))
	draw_circle(pos + Vector2(-5, 8), 2.5, Color("#294c1b"))
	draw_circle(pos + Vector2(5, 8), 2.5, Color("#294c1b"))
